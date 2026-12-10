package com.github.spacemex.customplugin.feature.jobs.builtin.v2;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardPlan;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewards;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.data.Ageable;
import org.bukkit.plugin.Plugin;

public final class ForagerJob {

    private ForagerJob() {}

    public static void register(Plugin plugin, JobsService jobs, PlacedBlockTracker placedBlocks) {
        NamespacedKey id = new NamespacedKey(plugin, "forager");

        jobs.registerJob(plugin, new Job(
                id,
                "Forager",
                "Earn experience and money by foraging wild flora",
                Material.SWEET_BERRIES,
                "customplugin.jobs.farmer",
                100,
                level -> 200L * level
        ));

        jobs.actions().registerRewardRule(plugin, id, JobActions.BLOCK_BREAK,
                (player, event) -> {
                    Material type = event.getBlock().getType();

                    if (type == Material.MELON) {
                        if (placedBlocks.isPlayerPlaced(event.getBlock())) {
                            return JobRewardPlan.none();
                        }
                        return JobRewardPlan.of(5L, JobRewards.money(0.30D));
                    }

                    if (type == Material.PUMPKIN) {
                        if (placedBlocks.isPlayerPlaced(event.getBlock())) {
                            return JobRewardPlan.none();
                        }
                        return JobRewardPlan.of(5L, JobRewards.money(0.30D));
                    }

                    if (type == Material.SUGAR_CANE) {
                        if (placedBlocks.isPlayerPlaced(event.getBlock())) {
                            return JobRewardPlan.none();
                        }
                        return JobRewardPlan.of(1L, JobRewards.money(0.05D));
                    }

                    if (event.getBlock().getBlockData() instanceof Ageable crop) {
                        if (type == Material.SWEET_BERRY_BUSH && crop.getAge() >= 2) {
                            return JobRewardPlan.of(1L, JobRewards.money(0.05D));
                        }

                        if (type == Material.COCOA && crop.getAge() == crop.getMaximumAge()) {
                            return JobRewardPlan.of(1L, JobRewards.money(0.1D));
                        }
                    }

                    return switch (type) {
                        case RED_MUSHROOM -> JobRewardPlan.of(2L, JobRewards.money(0.05D));
                        case BROWN_MUSHROOM -> JobRewardPlan.of(1L, JobRewards.money(0.03D));
                        default -> JobRewardPlan.none();
                    };
                });

        jobs.actions().registerRewardRule(plugin, id, JobActions.BLOCK_HARVEST,
                (player, event) -> {
                    if (event.getItemsHarvested().isEmpty()) {
                        return JobRewardPlan.none();
                    }

                    return switch (event.getHarvestedBlock().getType()) {
                        case SWEET_BERRY_BUSH -> JobRewardPlan.of(2L, JobRewards.money(0.1D));
                        case CAVE_VINES, CAVE_VINES_PLANT -> JobRewardPlan.of(2L, JobRewards.money(0.2D));
                        default -> JobRewardPlan.none();
                    };
                });
    }
}
