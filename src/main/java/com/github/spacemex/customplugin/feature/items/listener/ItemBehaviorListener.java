package com.github.spacemex.customplugin.feature.items.listener;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import com.github.spacemex.customplugin.api.items.behavior.ItemTrigger;
import com.github.spacemex.customplugin.api.items.event.CustomItemTriggerEvent;
import com.github.spacemex.customplugin.feature.items.ability.ItemAbilityDispatcher;
import com.github.spacemex.customplugin.feature.items.runtime.DefaultCustomItemsService;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public final class ItemBehaviorListener implements Listener {

    private final Plugin plugin;
    private final DefaultCustomItemsService items;
    private final ItemAbilityDispatcher abilityDispatcher;

    private final Set<UUID> executing = new HashSet<>();

    public ItemBehaviorListener(Plugin plugin, DefaultCustomItemsService items) {
        this.plugin = Objects.requireNonNull(plugin);
        this.items = Objects.requireNonNull(items);

        this.abilityDispatcher = new ItemAbilityDispatcher(plugin, items);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        ItemTrigger trigger = switch (event.getAction()) {
            case RIGHT_CLICK_AIR, RIGHT_CLICK_BLOCK -> ItemTrigger.RIGHT_CLICK;
            case LEFT_CLICK_AIR, LEFT_CLICK_BLOCK -> ItemTrigger.LEFT_CLICK;
            default -> null;
        };

        if (trigger == null) {
            return;
        }

        boolean airInteraction = event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_AIR;

        if (!airInteraction && (event.useInteractedBlock() == Event.Result.DENY || event.useItemInHand() == Event.Result.DENY)) {
            return;
        }

        dispatch(event.getPlayer(), event.getItem(), trigger, event, event.getHand());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        dispatch(player, player.getInventory().getItemInMainHand(), ItemTrigger.BLOCK_BREAK, event, EquipmentSlot.HAND);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!event.canBuild()) {
            return;
        }

        dispatch(event.getPlayer(), event.getItemInHand(), ItemTrigger.BLOCK_PLACE, event, event.getHand());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }

        if (event.getCause() != DamageCause.ENTITY_ATTACK && event.getCause() != DamageCause.ENTITY_SWEEP_ATTACK) {
            return;
        }

        if (event.getFinalDamage() <= 0.0) {
            return;
        }

        dispatch(player, player.getInventory().getItemInMainHand(), ItemTrigger.ENTITY_DAMAGE, event, EquipmentSlot.HAND);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        dispatch(event.getPlayer(), event.getItem(), ItemTrigger.CONSUME, event, event.getHand());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        dispatch(event.getPlayer(), event.getItemDrop().getItemStack(), ItemTrigger.ITEM_DROP, event, null);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        abilityDispatcher.cancelPending(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        abilityDispatcher.shutdown();
        executing.clear();
    }

    private void dispatch(Player player, ItemStack stack, ItemTrigger trigger, Event sourceEvent, EquipmentSlot hand) {
        if (!Bukkit.isPrimaryThread() || sourceEvent.isAsynchronous()) {
            return;
        }

        if (!player.isOnline() || player.getGameMode() != GameMode.SURVIVAL) {
            return;
        }

        var definition = items.identify(stack).orElse(null);

        if (definition == null || !items.canUse(player, definition)) {
            return;
        }

        var matching = definition.behaviors().stream().filter(behavior -> behavior.trigger() == trigger).toList();

        boolean hasMatchingAbility = definition.abilities().stream().anyMatch(ability -> ability.trigger() == trigger);

        if (matching.isEmpty() && !hasMatchingAbility) {
            return;
        }

        UUID playerId = player.getUniqueId();

        if (!executing.add(playerId)) {
            return;
        }

        try {
            ItemBehaviorContext context = new ItemBehaviorContext(player, definition, stack, trigger, sourceEvent, hand);
            CustomItemTriggerEvent event = new CustomItemTriggerEvent(context);

            plugin.getServer().getPluginManager().callEvent(event);

            if (event.isCancelled()) {
                return;
            }

            if (hasMatchingAbility) {
                abilityDispatcher.queue(context);
            }

            for (var behavior : matching) {
                if (items.getItem(definition.id()).orElse(null) != definition) {
                    break;
                }

                if (!player.isOnline() || !items.canUse(player, definition)) {
                    break;
                }

                try {
                    items.executeBehavior(context, behavior);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Failed to execute item behavior " + behavior.type().id() + " for item " + definition.id(), e);
                }
            }

        } finally {
            executing.remove(playerId);
        }
    }
}