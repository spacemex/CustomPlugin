package com.github.spacemex.customplugin.feature.jobs.builtin;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.plugin.Plugin;

public final class LumberjackJob {

    private LumberjackJob() {}

    public static void register(Plugin plugin, JobsService jobs, PlacedBlockTracker placedBlocks) {
        NamespacedKey id = new NamespacedKey(plugin, "lumberjack");

        jobs.registerJob(plugin, new Job(
                id,
                "Lumberjack",
                "Earn experience by harvesting trees.",
                Material.IRON_AXE,
                "customplugin.jobs.lumberjack",
                100,
                level -> 125L * level
        ));

        jobs.actions().registerRule(plugin, id, JobActions.BLOCK_BREAK,
                (player, event) -> {
                    if (placedBlocks.isPlayerPlaced(event.getBlock())) return 0L;
                    return Tag.LOGS.isTagged(event.getBlock().getType()) ? 10L : 0L;
                });
    }
}
