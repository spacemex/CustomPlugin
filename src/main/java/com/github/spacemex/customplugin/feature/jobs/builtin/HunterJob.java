package com.github.spacemex.customplugin.feature.jobs.builtin;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.feature.jobs.protection.MobSpawnTracker;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Enemy;
import org.bukkit.plugin.Plugin;

public final class HunterJob {

    private HunterJob() {}

    public static void register(Plugin plugin, JobsService jobs, MobSpawnTracker mobs) {
        NamespacedKey id = new NamespacedKey(plugin, "hunter");

        jobs.registerJob(plugin, new Job(
                id,
                "Hunter",
                "Earn experience by defeating hostile creatures.",
                Material.IRON_SWORD,
                "customplugin.jobs.hunter",
                100,
                level -> 150L * level
        ));

        jobs.actions().registerRule(plugin, id, JobActions.ENTITY_KILL,
                (player, event) -> {
                    if (!(event.getEntity() instanceof Enemy)) return 0L;
                    if (!mobs.isRewardEligible(event.getEntity())) return 0L;

                    return 15L;
                });
    }
}
