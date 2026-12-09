package com.github.spacemex.customplugin.feature.jobs;

import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.plugin.Plugin;

public final class BuiltinJobActions {

    private BuiltinJobActions() {}

    public static void register(Plugin plugin, DefaultJobActionRegistry registry, PlacedBlockTracker placedBlocks) {
        registry.registerAction(plugin, JobActions.BLOCK_BREAK, BlockBreakEvent::getPlayer, event -> placedBlocks.clear(event.getBlock()));
        registry.registerAction(plugin, JobActions.BLOCK_PLACE, e -> e.canBuild() ? e.getPlayer() : null);
        registry.registerAction(plugin, JobActions.ENTITY_KILL, e -> e.getEntity().getKiller());
        registry.registerAction(plugin, JobActions.FISH_CATCH, e -> e.getState() == PlayerFishEvent.State.CAUGHT_FISH ? e.getPlayer() : null);
        registry.registerAction(plugin, JobActions.ENTITY_BREED, e -> e.getBreeder() instanceof Player player ? player : null);
        registry.registerAction(plugin, JobActions.ENTITY_TAME, e -> e.getOwner() instanceof Player player ? player : null);
        registry.registerAction(plugin, JobActions.ENTITY_SHEAR, PlayerShearEntityEvent::getPlayer);
        registry.registerAction(plugin, JobActions.BLOCK_HARVEST, PlayerHarvestBlockEvent::getPlayer);
        registry.registerAction(plugin, JobActions.FURNACE_EXTRACT, FurnaceExtractEvent::getPlayer);
        registry.registerAction(plugin, JobActions.ITEM_ENCHANT, EnchantItemEvent::getEnchanter);
        registry.registerAction(plugin, JobActions.ITEM_CRAFT, e -> e.getView().getPlayer() instanceof Player player ? player : null);
        registry.registerAction(plugin, JobActions.ENTITY_CONSUME, PlayerItemConsumeEvent::getPlayer);
    }
}
