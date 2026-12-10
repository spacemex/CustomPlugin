package com.github.spacemex.customplugin.feature.jobs.builtin;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.data.Ageable;
import org.bukkit.plugin.Plugin;

public final class FarmerJob {

    private FarmerJob() {}

    public static void register(Plugin plugin, JobsService jobs, PlacedBlockTracker placedBlocks) {
        NamespacedKey id = new NamespacedKey(plugin, "farmer");

        jobs.registerJob(plugin, new Job(
                id,
                "Farmer",
                "Earn experience by harvesting mature crops.",
                Material.IRON_HOE,
                "customplugin.jobs.farmer",
                100,
                level -> 100L * level
        ));

        jobs.actions().registerRule(plugin, id, JobActions.BLOCK_BREAK,
                (player, event) -> {
                    Material type = event.getBlock().getType();

                    if (type == Material.MELON) {
                        if (placedBlocks.isPlayerPlaced(event.getBlock())) return 0L;
                        return 7L;
                    }

                    if (type == Material.PUMPKIN) {
                        if (placedBlocks.isPlayerPlaced(event.getBlock())) return 0L;
                        return 8L;
                    }

                    if (!(event.getBlock().getBlockData() instanceof Ageable crop)) return 0L;

                    if (type == Material.SUGAR_CANE) {
                        if (placedBlocks.isPlayerPlaced(event.getBlock())) return 0L;
                        return 2L;
                    }

                    if (crop.getAge() != crop.getMaximumAge()) return 0L;

                    return switch (event.getBlock().getType()) {
                        case WHEAT -> 5L;
                        case CARROTS, POTATOES -> 5L;
                        case BEETROOTS -> 8L;
                        case NETHER_WART -> 8L;
                        case COCOA -> 5L;
                        default -> 0L;
                    };
                });

        jobs.actions().registerRule(plugin, id, JobActions.BLOCK_HARVEST,
                (player, event) -> {
                    if (event.getItemsHarvested().isEmpty()) return 0L;

                    return switch (event.getHarvestedBlock().getType()) {
                        case SWEET_BERRY_BUSH -> 3L;
                        case CAVE_VINES, CAVE_VINES_PLANT -> 3L;
                        case MELON -> 7L;
                        default -> 0L;
                    };
                });
    }
}
