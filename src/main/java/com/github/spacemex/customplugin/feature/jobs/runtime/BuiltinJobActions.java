package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.*;
import org.bukkit.plugin.Plugin;

public final class BuiltinJobActions {

    private BuiltinJobActions() {
    }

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
        registry.registerAction(plugin, JobActions.BLOCK_FERTILIZE, event -> event.getBlocks().isEmpty() ? null : event.getPlayer());
        registry.registerAction(plugin, JobActions.BUCKET_FILL, PlayerBucketFillEvent::getPlayer);
        registry.registerAction(plugin, JobActions.BUCKET_EMPTY, PlayerBucketEmptyEvent::getPlayer);
        registry.registerAction(plugin, JobActions.ITEM_BREAK, PlayerItemBreakEvent::getPlayer);
        registry.registerAction(plugin, JobActions.ENTITY_DAMAGE, BuiltinJobActions::resolveAttacker);
        registry.registerAction(plugin, JobActions.ADVANCEMENT_COMPLETE, PlayerAdvancementDoneEvent::getPlayer);
        registry.registerAction(plugin, JobActions.WORLD_CHANGE, PlayerChangedWorldEvent::getPlayer);
    }

    private static Player resolveAttacker(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity)) {
            return null;
        }

        if (event.getFinalDamage() <= 0.0) {
            return null;
        }

        if (event.getDamager() instanceof Player player) {
            return player;
        }

        if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player player) {
            return player;
        }

        return null;
    }
}
