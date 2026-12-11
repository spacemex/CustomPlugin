package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.JobProgress;
import com.github.spacemex.customplugin.api.jobs.PlayerJobProfile;
import com.github.spacemex.customplugin.api.jobs.event.JobProfileLoadedEvent;
import com.github.spacemex.customplugin.feature.jobs.storage.JobRepository;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.UnaryOperator;
import java.util.logging.Level;

final class JobsProfileStore {

    private final Plugin plugin;
    private final JobRepository repository;

    private final Map<UUID, PlayerJobProfile> profiles = new HashMap<>();
    private final Map<UUID, CompletableFuture<PlayerJobProfile>> pendingLoads = new HashMap<>();

    private final Set<UUID> dirtyProfiles = new HashSet<>();
    private Set<UUID> savingProfiles = Set.of();

    private CompletableFuture<Void> pendingSave;

    JobsProfileStore(Plugin plugin, JobRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    boolean isLoaded(UUID playerId) {
        return profiles.containsKey(playerId);
    }

    void requestLoad(UUID playerId) {
        Objects.requireNonNull(playerId);

        if (isLoaded(playerId) || pendingLoads.containsKey(playerId)) return;

        pendingLoads.put(playerId, repository.load(playerId));
    }

    PlayerJobProfile getProfile(UUID playerId) {
        PlayerJobProfile profile = profiles.get(playerId);

        if (profile == null) {
            throw new IllegalStateException("Job profile is not loaded: " + playerId);
        }

        return profile;
    }

    void put(UUID playerId, NamespacedKey jobId, JobProgress progress) {
        PlayerJobProfile previous = getProfile(playerId);

        Map<NamespacedKey, JobProgress> updated = new HashMap<>(previous.jobs());

        updated.put(jobId, progress);

        profiles.put(playerId, new PlayerJobProfile(playerId, updated));
        dirtyProfiles.add(playerId);
    }

    void poll(UnaryOperator<PlayerJobProfile> normalizer) {
        List<PlayerJobProfile> loadedProfiles = new ArrayList<>();

        var iterator = pendingLoads.entrySet().iterator();

        while (iterator.hasNext()) {
            var entry = iterator.next();
            UUID playerId = entry.getKey();
            var future = entry.getValue();

            if (!future.isDone()) {
                continue;
            }

            try {
                PlayerJobProfile original = future.join();
                PlayerJobProfile normalized = normalizer.apply(original);

                profiles.put(playerId, normalized);

                if (!original.equals(normalized)) {
                    dirtyProfiles.add(playerId);
                }

                loadedProfiles.add(normalized);

            } catch (CompletionException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to load job profile: " + playerId, e.getCause());
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to normalize job profile: " + playerId, e);
            }

            iterator.remove();
        }

        finishSave();

        for (PlayerJobProfile profile : loadedProfiles) {
            plugin.getServer().getPluginManager().callEvent(new JobProfileLoadedEvent(profile));
        }
    }
    void flush() {
        finishSave();

        if (pendingSave != null || dirtyProfiles.isEmpty()) return;

        Set<UUID> ids = Set.copyOf(dirtyProfiles);

        List<PlayerJobProfile> snapshots = ids.stream().map(profiles::get).toList();

        pendingSave = repository.save(snapshots);
        savingProfiles = ids;
        dirtyProfiles.removeAll(ids);
    }

    private void finishSave() {
        if (pendingSave == null || !pendingSave.isDone()) return;

        try {
            pendingSave.join();
        } catch (CompletionException e) {
            dirtyProfiles.addAll(savingProfiles);

            plugin.getLogger().log(Level.SEVERE, "Failed to save job profiles", e.getCause());
        } finally {
            pendingSave = null;
            savingProfiles = Set.of();
        }
    }

    void shutdown() {
        awaitPendingSave();
        flush();
        awaitPendingSave();

        if (!dirtyProfiles.isEmpty()) {
            plugin.getLogger().severe("Shutdown finished with " + dirtyProfiles.size() + " unsaved job profiles!");
        }

        pendingLoads.clear();
        profiles.clear();
        dirtyProfiles.clear();
    }

    private void awaitPendingSave() {
        if (pendingSave == null) return;

        pendingSave.handle((result, error) -> null).join();
        finishSave();
    }

    void replaceProfile(PlayerJobProfile profile) {
        UUID playerId = profile.playerId();
        PlayerJobProfile previous = getProfile(playerId);

        if (previous.equals(profile)) {
            return;
        }

        profiles.put(playerId, profile);
        dirtyProfiles.add(playerId);
    }
}
