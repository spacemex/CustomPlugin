package com.github.spacemex.customplugin.feature.jobs.builtin;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

public final class ExcavatorJob {

    private ExcavatorJob() {}

    public static void register(Plugin plugin, JobsService jobs, PlacedBlockTracker placedBlocks) {
        NamespacedKey id = new NamespacedKey(plugin, "excavator");

        jobs.registerJob(plugin, new Job(
                id,
                "Excavator",
                "Earn experience by digging natural terrain.",
                Material.IRON_SHOVEL,
                "customplugin.jobs.excavator",
                100,
                level -> 75L * level
        ));

        jobs.actions().registerRule(plugin, id, JobActions.BLOCK_BREAK,
                (player, event) -> {
                    if (placedBlocks.isPlayerPlaced(event.getBlock())) return 0L;

                    return switch (event.getBlock().getType()) {
                        case DIRT, GRASS_BLOCK -> 1L;
                        case COARSE_DIRT, ROOTED_DIRT -> 2L;
                        case SAND, RED_SAND -> 2L;
                        case GRAVEL -> 3L;
                        case SOUL_SAND, SOUL_SOIL -> 4L;
                        case CLAY -> 5L;
                        case MUD -> 3L;
                        default -> 0L;
                    };
                });
    }
}
