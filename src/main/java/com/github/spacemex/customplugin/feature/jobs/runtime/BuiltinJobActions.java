package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.api.jobs.event.JobStationResultEvent;
import com.github.spacemex.customplugin.api.jobs.registration.JobRegistrar;
import com.github.spacemex.customplugin.api.jobs.registration.RegisterComponent;
import com.github.spacemex.customplugin.api.jobs.registration.RegistrationPhase;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.*;

import java.util.Objects;

public final class BuiltinJobActions {

    private final PlacedBlockTracker placedBlocks;

    public BuiltinJobActions(PlacedBlockTracker placedBlocks) {
        this.placedBlocks = Objects.requireNonNull(placedBlocks);
    }

    @RegisterComponent(RegistrationPhase.ACTION)
    public void registerBlockActions(JobRegistrar registrar) {
        registrar.action(JobActions.BLOCK_BREAK, BlockBreakEvent::getPlayer, event -> placedBlocks.clear(event.getBlock()));
        registrar.action(JobActions.BLOCK_PLACE, event -> event.canBuild() ? event.getPlayer() : null);
        registrar.action(JobActions.BLOCK_HARVEST, PlayerHarvestBlockEvent::getPlayer);
        registrar.action(JobActions.BLOCK_FERTILIZE, event -> event.getBlocks().isEmpty() ? null : event.getPlayer());
    }

    @RegisterComponent(RegistrationPhase.ACTION)
    public void registerStationActions(JobRegistrar registrar) {
        registrar.action(JobActions.SMITH_ITEM, event -> event.getStation() == JobStationResultEvent.Station.SMITHING ? event.getPlayer() : null);
        registrar.action(JobActions.ANVIL_USE, event -> event.getStation() == JobStationResultEvent.Station.ANVIL ? event.getPlayer() : null);
        registrar.action(JobActions.VILLAGER_TRADE, event -> event.getStation() == JobStationResultEvent.Station.MERCHANT ? event.getPlayer() : null);
        registrar.action(JobActions.CRAFT_TAKE, event -> event.getStation() == JobStationResultEvent.Station.CRAFTING ? event.getPlayer() : null);
    }

    @RegisterComponent(RegistrationPhase.ACTION)
    public void registerBiomeActions(JobRegistrar registrar) {
        registrar.action(JobActions.BIOME_ENTER, event -> event.getPreviousBiome() != null ? event.getPlayer() : null);
        registrar.action(JobActions.BIOME_DISCOVER, event -> event.isFirstDiscovery() ? event.getPlayer() : null);
    }

    @RegisterComponent(RegistrationPhase.ACTION)
    public void registerCombatActions(JobRegistrar registrar) {
        registrar.action(JobActions.ENTITY_KILL, event -> event.getEntity().getKiller());
        registrar.action(JobActions.ENTITY_DAMAGE, BuiltinJobActions::resolveAttacker);
    }

    @RegisterComponent(RegistrationPhase.ACTION)
    public void registerAnimalActions(JobRegistrar registrar) {
        registrar.action(JobActions.ENTITY_BREED, event -> event.getBreeder() instanceof Player player ? player : null);
        registrar.action(JobActions.ENTITY_TAME, event -> event.getOwner() instanceof Player player ? player : null);
        registrar.action(JobActions.ENTITY_SHEAR, PlayerShearEntityEvent::getPlayer);
        registrar.action(JobActions.FISH_CATCH, event -> event.getState() == PlayerFishEvent.State.CAUGHT_FISH ? event.getPlayer() : null);
    }

    @RegisterComponent(RegistrationPhase.ACTION)
    public void registerItemActions(JobRegistrar registrar) {
        registrar.action(JobActions.FURNACE_EXTRACT, FurnaceExtractEvent::getPlayer);
        registrar.action(JobActions.ITEM_ENCHANT, EnchantItemEvent::getEnchanter);
        registrar.action(JobActions.ITEM_CRAFT, event -> event.getView().getPlayer() instanceof Player player ? player : null);
        registrar.action(JobActions.ENTITY_CONSUME, PlayerItemConsumeEvent::getPlayer);
        registrar.action(JobActions.ITEM_BREAK, PlayerItemBreakEvent::getPlayer);
        registrar.action(JobActions.BUCKET_FILL, PlayerBucketFillEvent::getPlayer);
        registrar.action(JobActions.BUCKET_EMPTY, PlayerBucketEmptyEvent::getPlayer);
    }

    @RegisterComponent(RegistrationPhase.ACTION)
    public void registerExplorationActions(JobRegistrar registrar) {
        registrar.action(JobActions.ADVANCEMENT_COMPLETE, PlayerAdvancementDoneEvent::getPlayer);
        registrar.action(JobActions.WORLD_CHANGE, PlayerChangedWorldEvent::getPlayer);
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