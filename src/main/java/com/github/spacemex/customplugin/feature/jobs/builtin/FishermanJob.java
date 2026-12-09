package com.github.spacemex.customplugin.feature.jobs.builtin;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.plugin.Plugin;

public final class FishermanJob {

    private FishermanJob() {
    }

    public static void register(Plugin plugin, JobsService jobs) {
        NamespacedKey id = new NamespacedKey(plugin, "fisherman");

        jobs.registerJob(plugin, new Job(
                id,
                "Fisherman",
                "Earn experience by catching fish and treasure.",
                Material.FISHING_ROD,
                "customplugin.jobs.fisherman",
                100,
                level -> 80L * level
        ));

        jobs.actions().registerRule(plugin, id, JobActions.FISH_CATCH,
                (player, event) -> {
                    if (!(event.getCaught() instanceof Item item)) return 0L;

                    return switch (item.getItemStack().getType()) {
                        case COD -> 10L;
                        case SALMON -> 12L;
                        case TROPICAL_FISH -> 20L;
                        case PUFFERFISH -> 15L;
                        case ENCHANTED_BOOK, NAME_TAG, NAUTILUS_SHELL, SADDLE -> 35L;
                        default -> 2L;
                    };
                });
    }
}
