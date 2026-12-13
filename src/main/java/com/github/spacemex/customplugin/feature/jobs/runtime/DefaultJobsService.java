package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.*;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdministrationService;
import com.github.spacemex.customplugin.api.jobs.event.JobExperienceGainEvent;
import com.github.spacemex.customplugin.api.jobs.event.JobJoinEvent;
import com.github.spacemex.customplugin.api.jobs.event.JobLeaveEvent;
import com.github.spacemex.customplugin.api.jobs.event.JobLevelUpEvent;
import com.github.spacemex.customplugin.feature.jobs.condition.DefaultJobConditionRegistry;
import com.github.spacemex.customplugin.feature.jobs.curve.DefaultExperienceCurveRegistry;
import com.github.spacemex.customplugin.feature.jobs.definition.CompiledJobAction;
import com.github.spacemex.customplugin.feature.jobs.definition.CompiledJobDefinition;
import com.github.spacemex.customplugin.feature.jobs.storage.JobRepository;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;

import java.util.*;

public final class DefaultJobsService implements JobsService, Listener {

    private final Map<NamespacedKey, RegisteredJob> jobs = new LinkedHashMap<>();

    private final JobProfileStore profiles;

    private final JobPermissions permissions;
    private final DefaultJobActionRegistry actionRegistry;
    private final DefaultJobRewardRegistry rewardRegistry;
    private final DefaultJobConditionRegistry conditionRegistry;
    private final DefaultExperienceCurveRegistry curveRegistry;
    private final JobAdministrationService administrationService;
    private final LevelRewardDispatcher levelRewardDispatcher;

    public DefaultJobsService(Plugin plugin, int defaultLimit, JobRepository repository) {
        this.permissions = new JobPermissions(defaultLimit);
        this.curveRegistry = new DefaultExperienceCurveRegistry();
        this.conditionRegistry = new DefaultJobConditionRegistry();
        this.rewardRegistry = new DefaultJobRewardRegistry();
        this.levelRewardDispatcher = new LevelRewardDispatcher(plugin, rewardRegistry);
        this.actionRegistry = new DefaultJobActionRegistry(plugin, this);
        this.profiles = new JobProfileStore(plugin, repository);
        this.administrationService = new DefaultJobAdministrationService(this, profiles);
    }

    @Override
    public DefaultJobActionRegistry actions() {
        return actionRegistry;
    }

    boolean ownsJob(Plugin owner, NamespacedKey id) {
        RegisteredJob registered = jobs.get(id);
        return registered != null && registered.owner() == owner;
    }

    public void shutdown() {
        actionRegistry.shutdown();
        rewardRegistry.shutdown();
        conditionRegistry.shutdown();
        curveRegistry.shutdown();

        profiles.shutdown();

        jobs.clear();
    }

    @Override
    public void registerJob(Plugin owner, Job job) {
        Objects.requireNonNull(owner);
        Objects.requireNonNull(job);

        if (jobs.containsKey(job.id())) {
            throw new IllegalArgumentException("Job already registered: " + job.id());
        }

        if (job.id().toString().length() > 255) {
            throw new IllegalArgumentException("Job identifier exceeds 255 characters: " + job.id());
        }

        jobs.put(job.id(), new RegisteredJob(owner, job));
    }

    @Override
    public boolean unregisterJob(Plugin owner, NamespacedKey id) {
        if (!ownsJob(owner, id)) return false;

        actionRegistry.removeJob(id);
        jobs.remove(id);
        return true;
    }

    @Override
    public void unregisterJobs(Plugin owner) {
        jobs.values().removeIf(registered -> {
            if (registered.owner() != owner) return false;

            actionRegistry.removeJob(registered.job().id());
            return true;
        });
    }

    @Override
    public Optional<Job> getJob(NamespacedKey id) {
        return Optional.ofNullable(jobs.get(id)).map(RegisteredJob::job);
    }

    @Override
    public Collection<Job> getJobs() {
        return jobs.values().stream().map(RegisteredJob::job).toList();
    }

    @Override
    public boolean isRegistered(NamespacedKey id) {
        return jobs.containsKey(id);
    }

    @Override
    public int getJobLimit(Player player) {
        return permissions.getJobLimit(player);
    }

    @Override
    public boolean canAccessJob(Player player, Job job) {
        return permissions.canAccessJob(player, job);
    }

    @Override
    public PlayerJobProfile getProfile(UUID playerId) {
        PlayerJobProfile current = profiles.getProfile(playerId);
        PlayerJobProfile normalized = normalizeProfile(current);

        if (normalized != current) {
            profiles.replaceProfile(normalized);
        }

        return normalized;
    }

    @Override
    public JoinJobResult joinJob(Player player, NamespacedKey id) {
        UUID playerId = player.getUniqueId();

        if (!isProfileLoaded(playerId)) {
            requestProfileLoad(playerId);
            return JoinJobResult.PROFILE_NOT_LOADED;
        }

        Job job = getJob(id).orElse(null);

        if (job == null) {
            return JoinJobResult.JOB_NOT_FOUND;
        }

        PlayerJobProfile profile = getProfile(playerId);

        if (profile.isActive(id)) {
            return JoinJobResult.ALREADY_JOINED;
        }

        if (!canAccessJob(player, job)) {
            return JoinJobResult.NO_PERMISSION;
        }

        if (!canJoinMoreJobs(player)) {
            return JoinJobResult.LIMIT_REACHED;
        }

        boolean rejoining = profile.hasJob(id);

        JobProgress progress = profile.getProgress(id).map(previous -> previous.withActive(true)).orElseGet(JobProgress::create);

        profiles.put(playerId, id, progress);

        Bukkit.getPluginManager().callEvent(new JobJoinEvent(playerId, id, progress, rejoining));

        return JoinJobResult.SUCCESS;
    }

    @Override
    public boolean leaveJob(UUID playerId, NamespacedKey id) {
        if (!isProfileLoaded(playerId)) return false;

        JobProgress progress = getProfile(playerId).getProgress(id).orElse(null);

        if (progress == null || !progress.active()) return false;

        JobProgress updated = progress.withActive(false);

        profiles.put(playerId, id, updated);

        Bukkit.getPluginManager().callEvent(new JobLeaveEvent(playerId, id, updated));

        return true;
    }

    @Override
    public Optional<ExperienceGain> awardExperience(Player player, NamespacedKey id, long amount) {
        return awardExperience(player, id, amount, null);
    }

    Optional<ExperienceGain> awardExperience(Player player, NamespacedKey id, long amount, NamespacedKey actionId) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Experience amount must be positive");
        }

        UUID playerId = player.getUniqueId();

        if (!isProfileLoaded(playerId)) return Optional.empty();

        Job job = getJob(id).orElse(null);

        if (job == null || !canAccessJob(player, job)) return Optional.empty();

        JobProgress progress = getProfile(playerId).getProgress(id).orElse(null);

        if (progress == null || !progress.active()) return Optional.empty();
        if (job.isMaxLevel(progress.level())) return Optional.empty();

        ExperienceGain result = JobProgression.award(playerId, job, progress, amount);

        profiles.put(playerId, id, result.current());

        var pluginManager = Bukkit.getPluginManager();

        pluginManager.callEvent(new JobExperienceGainEvent(result, actionId));

        if (result.hasLeveledUp()) {
            pluginManager.callEvent(new JobLevelUpEvent(result));
            levelRewardDispatcher.dispatch(player, job, result);
        }

        return Optional.of(result);
    }

    @Override
    public boolean isProfileLoaded(UUID playerId) {
        return profiles.isLoaded(playerId);
    }

    @Override
    public void requestProfileLoad(UUID playerId) {
        profiles.requestLoad(playerId);
    }

    public void pollProfiles() {
        profiles.poll(this::normalizeProfile);
    }

    public void saveProfiles() {
        profiles.flush();
    }

    @Override
    public DefaultJobRewardRegistry rewards() {
        return rewardRegistry;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        requestProfileLoad(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        saveProfiles();
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        Plugin owner = event.getPlugin();

        unregisterJobs(owner);

        actionRegistry.unregisterActions(owner);
        rewardRegistry.unregisterAll(owner);
        conditionRegistry.unregisterAll(owner);
        curveRegistry.unregisterAll(owner);
    }

    @Override
    public DefaultJobConditionRegistry conditions() {
        return conditionRegistry;
    }

    @Override
    public DefaultExperienceCurveRegistry curves() {
        return curveRegistry;
    }

    @Override
    public JobAdministrationService administration() {
        return administrationService;
    }

    private PlayerJobProfile normalizeProfile(PlayerJobProfile profile) {
        Map<NamespacedKey, JobProgress> updated = null;

        for (var entry : profile.jobs().entrySet()) {
            NamespacedKey jobId = entry.getKey();
            JobProgress previous = entry.getValue();

            Job job = getJob(jobId).orElse(null);

            if (job == null) {
                continue;
            }

            JobProgress normalized = JobProgression.normalize(job, previous);

            if (normalized.equals(previous)) {
                continue;
            }

            if (updated == null) {
                updated = new HashMap<>(profile.jobs());
            }

            updated.put(jobId, normalized);
        }

        if (updated == null) {
            return profile;
        }

        return new PlayerJobProfile(profile.playerId(), updated);
    }

    public void replaceYamlJobs(Plugin owner, Map<NamespacedKey, Job> previousJobs, Collection<CompiledJobDefinition> replacements) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Jobs must be replaced on the server thread");
        }

        Objects.requireNonNull(owner);
        Objects.requireNonNull(previousJobs);
        Objects.requireNonNull(replacements);

        Map<NamespacedKey, RegisteredJob> staged = new LinkedHashMap<>(jobs);
        Set<NamespacedKey> replacedIds = new HashSet<>();
        List<CompiledJobAction<?>> compiledActions = new ArrayList<>();

        for (var entry : previousJobs.entrySet()) {
            NamespacedKey id = entry.getKey();
            RegisteredJob registered = staged.get(id);

            if (registered == null || registered.owner() != owner || registered.job() != entry.getValue()) {
                throw new IllegalStateException("Job registration changed unexpectedly: " + id);
            }

            staged.remove(id);
            replacedIds.add(id);
        }

        for (CompiledJobDefinition definition : replacements) {
            Job job = definition.job();

            if (job.id().toString().length() > 255) {
                throw new IllegalArgumentException("Job identifier exceeds 255 characters: " + job.id());
            }

            RegisteredJob existing = staged.putIfAbsent(job.id(), new RegisteredJob(owner, job));

            if (existing != null) {
                throw new IllegalArgumentException("Job identifier already registered: " + job.id());
            }

            replacedIds.add(job.id());
            compiledActions.addAll(definition.actions());
        }

        actionRegistry.replaceJobRules(replacedIds, compiledActions);

        jobs.clear();
        jobs.putAll(staged);
    }

    private record RegisteredJob(Plugin owner, Job job) {
    }
}
