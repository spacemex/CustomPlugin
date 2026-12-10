package com.github.spacemex.customplugin.feature.jobs.protection;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class MobSpawnTracker implements Listener {

    private final NamespacedKey spawnReasonKey;

    private final Set<String> blockReasons;

    private final boolean allowUnknown;

    public MobSpawnTracker(Plugin plugin, Collection<String> blockReasons, boolean allowUnknown) {
        this.spawnReasonKey = new NamespacedKey(plugin, "jobs/spawn_reason");
        this.blockReasons = blockReasons.stream().map(String::trim).map(reason -> reason.toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
        this.allowUnknown = allowUnknown;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        event.getEntity().getPersistentDataContainer().set(spawnReasonKey, PersistentDataType.STRING,
                event.getSpawnReason().toString());
    }

    public String getSpawnReason(Entity entity) {
        return entity.getPersistentDataContainer().get(spawnReasonKey, PersistentDataType.STRING);
    }

    public boolean isRewardEligible(Entity entity) {
        String reason = getSpawnReason(entity);

        if (reason == null) {
            return allowUnknown;
        }

        return !blockReasons.contains(reason);
    }
}
