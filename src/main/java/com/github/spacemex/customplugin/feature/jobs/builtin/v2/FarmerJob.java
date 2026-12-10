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
                        return  JobRewardPlan.of(5L, JobRewards.money(0.30D));
                    }

                    if (type == Material.SUGAR_CANE) {
                        if (placedBlocks.isPlayerPlaced(event.getBlock())) {
                            return JobRewardPlan.none();
                        }
                        return  JobRewardPlan.of(1L, JobRewards.money(0.05D));
                    }

                    if (type == Material.KELP_PLANT) {
                        if (placedBlocks.isPlayerPlaced(event.getBlock())) {
                            return JobRewardPlan.none();
                        }
                        return  JobRewardPlan.of(1L, JobRewards.money(0.01D));
                    }

                    if (!(event.getBlock().getBlockData() instanceof Ageable crop)) {
                        return  JobRewardPlan.none();
                    }

                    if (type == Material.SWEET_BERRY_BUSH && crop.getAge() >= 2) {
                        return JobRewardPlan.of(1L, JobRewards.money(0.05D));
                    }

                    if (crop.getAge() != crop.getMaximumAge()) {
                        return  JobRewardPlan.none();
                    }

                    return switch (type) {
                        case WHEAT -> JobRewardPlan.of(3L, JobRewards.money(0.3D));
                        case POTATOES, CARROTS -> JobRewardPlan.of(2L, JobRewards.money(0.1D));
                        case BEETROOTS -> JobRewardPlan.of(5L, JobRewards.money(0.75D));
                        case COCOA ->  JobRewardPlan.of(1L, JobRewards.money(0.1D));
                        case NETHER_WART ->  JobRewardPlan.of(7L, JobRewards.money(0.90D));
                        default -> JobRewardPlan.none();
                    };
                });
    }
}
