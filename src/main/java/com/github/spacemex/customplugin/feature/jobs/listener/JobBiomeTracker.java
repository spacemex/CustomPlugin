package com.github.spacemex.customplugin.feature.jobs.listener;

import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.event.JobBiomeVisitEvent;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class JobBiomeTracker implements Listener {

    private final Plugin plugin;
    private final JobsService jobs;

    private final Map<UUID, NamespacedKey> currentBiomes = new HashMap<>();

    public JobBiomeTracker(Plugin plugin, JobsService jobs) {
        this.plugin = Objects.requireNonNull(plugin);
        this.jobs = Objects.requireNonNull(jobs);
    }

    public void sample() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            sample(player);
        }
    }

    private void sample(Player player) {
        UUID playerId = player.getUniqueId();

        if (player.getGameMode() != GameMode.SURVIVAL || !jobs.isProfileLoaded(playerId)) {
            currentBiomes.remove(playerId);
            return;
        }

        var location = player.getLocation();

        NamespacedKey biome = player.getWorld().getBiome(location).getKey();
        NamespacedKey previous = currentBiomes.put(playerId, biome);

        if (biome.equals(previous)) {
            return;
        }

        NamespacedKey discoveryKey = new NamespacedKey(plugin, "jobs/biomes/" + biome.getNamespace() + "/" + biome.getKey());

        var data = player.getPersistentDataContainer();
        boolean firstDiscovery = !data.has(discoveryKey, PersistentDataType.BYTE);

        if (firstDiscovery) {
            data.set(discoveryKey, PersistentDataType.BYTE, (byte) 1);
        }

        if (previous == null && !firstDiscovery) {
            return;
        }

        plugin.getServer().getPluginManager().callEvent(
                new JobBiomeVisitEvent(player, previous, biome, firstDiscovery));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        currentBiomes.remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        currentBiomes.clear();
    }
}