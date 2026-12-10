package com.github.spacemex.customplugin.feature.jobs.builtin;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionContext;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

public final class MinerJob {

    private MinerJob() {
    }

    public static void register(Plugin plugin, JobsService jobs, PlacedBlockTracker placedBlocks) {
        NamespacedKey id = new NamespacedKey(plugin, "miner");

        jobs.registerJob(plugin, new Job(
                id,
                "Miner",
                "Earn experience by mining ores and materials.",
                Material.IRON_PICKAXE,
                "customplugin.jobs.miner",
                100,
                level -> 100L * level
        ));

        // Test Of Conditions
        var naturalBlock = jobs.conditions().compile(new NamespacedKey(plugin, "player-placed"),
                JobActions.BLOCK_BREAK, false);

        jobs.actions().registerRule(plugin, id, JobActions.BLOCK_BREAK,
                (player, event) -> {
                    // Test Start
                    var progress = jobs.getProgress(player.getUniqueId(), id).orElse(null);

                    if (progress == null) {
                        return 0L;
                    }

                    var context = new JobConditionContext(player, id, JobActions.BLOCK_BREAK.id(), progress);

                    if (!naturalBlock.test(context, event)) {
                        return 0L;
                    }
                    // Test End
                    return switch (event.getBlock().getType()) {
                        case STONE, DEEPSLATE -> 1L;
                        case COAL_ORE, DEEPSLATE_COAL_ORE -> 5L;
                        case COPPER_ORE, DEEPSLATE_COPPER_ORE -> 8L;
                        case IRON_ORE, DEEPSLATE_IRON_ORE -> 10L;
                        case GOLD_ORE, DEEPSLATE_GOLD_ORE -> 20L;
                        case REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE -> 15L;
                        case LAPIS_ORE, DEEPSLATE_LAPIS_ORE -> 15L;
                        case DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE -> 50L;
                        case EMERALD_ORE, DEEPSLATE_EMERALD_ORE -> 75L;
                        case NETHER_QUARTZ_ORE -> 8L;
                        case NETHER_GOLD_ORE -> 10L;
                        case ANCIENT_DEBRIS -> 100L;
                        default -> 0L;
                    };
                });
    }
}
