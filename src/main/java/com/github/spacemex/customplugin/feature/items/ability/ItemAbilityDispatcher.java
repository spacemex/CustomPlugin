package com.github.spacemex.customplugin.feature.items.ability;

import com.github.spacemex.customplugin.api.items.ability.ItemAbility;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import com.github.spacemex.customplugin.api.items.behavior.ItemTrigger;
import com.github.spacemex.customplugin.api.items.event.ItemAbilityActivateEvent;
import com.github.spacemex.customplugin.feature.items.runtime.DefaultCustomItemsService;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public final class ItemAbilityDispatcher {

    private final Plugin plugin;
    private final DefaultCustomItemsService items;
    private final Map<CooldownKey, Long> cooldowns = new HashMap<>();
    private final Map<ActivationKey, Object> pending = new HashMap<>();
    private boolean activating;
    private long lastCleanup = System.nanoTime();

    public ItemAbilityDispatcher(Plugin plugin, DefaultCustomItemsService items) {
        this.plugin = Objects.requireNonNull(plugin);
        this.items = Objects.requireNonNull(items);
    }

    public void queue(ItemBehaviorContext context) {
        if (activating || !plugin.isEnabled() || !context.trigger().supportsAbility() || context.slot() == null) {
            return;
        }

        if (context.trigger().isClick() && (context.slot() != EquipmentSlot.HAND || !(context.sourceEvent() instanceof PlayerInteractEvent))) {
            return;
        }

        boolean hasMatchingAbility = context.item().abilities().stream().anyMatch(ability -> ability.trigger() == context.trigger());

        if (!hasMatchingAbility) {
            return;
        }

        var player = context.player();

        ActivationKey key = new ActivationKey(player.getUniqueId(), context.item().id(), context.trigger(), context.slot());

        Object token = new Object();

        if (pending.putIfAbsent(key, token) != null) {
            return;
        }

        int heldSlot = player.getInventory().getHeldItemSlot();
        UUID worldId = player.getWorld().getUID();

        try {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (pending.get(key) != token) {
                    return;
                }

                activating = true;

                try {
                    activate(context, heldSlot, worldId);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Ability activation failed for " + context.item().id(), e);
                } finally {
                    activating = false;
                    pending.remove(key, token);
                }
            });

        } catch (RuntimeException e) {
            pending.remove(key, token);
            throw e;
        }
    }

    private void activate(ItemBehaviorContext context, int heldSlot, UUID worldId) {
        long now = System.nanoTime();

        cleanupExpiredCooldowns(now);

        if (!isActivationValid(context, heldSlot, worldId)) {
            return;
        }

        var player = context.player();

        String failure = null;

        for (ItemAbility ability : context.item().abilities()) {
            if (ability.trigger() != context.trigger()) {
                continue;
            }

            ItemBehaviorContext abilityContext = context.withAbility(ability.id());

            if (!ability.conditions().matches(abilityContext, items.conditions())) {
                if (failure == null) {
                    failure = "Ability conditions are not satisfied.";
                }

                continue;
            }

            CooldownKey key = new CooldownKey(player.getUniqueId(), context.item().id(), ability.id());

            long remaining = remainingNanos(key, now);

            if (remaining > 0L) {
                if (failure == null) {
                    long seconds = (long) Math.ceil(remaining / 1_000_000_000.0);
                    failure = "Ability on cooldown for " + seconds + "s.";
                }

                continue;
            }

            if (ability.consumeItem() > 0 && player.getInventory().getItemInMainHand().getAmount() < ability.consumeItem()) {
                if (failure == null) {
                    failure = "Not enough items.";
                }

                continue;
            }

            for (var behavior : ability.behaviors()) {
                items.behaviors().validate(behavior);
            }

            ItemAbilityActivateEvent event = new ItemAbilityActivateEvent(abilityContext, ability);

            plugin.getServer().getPluginManager().callEvent(event);

            if (event.isCancelled()) {
                return;
            }

            if (!ability.conditions().matches(abilityContext, items.conditions())) {
                return;
            }

            for (var behavior : ability.behaviors()) {
                items.behaviors().validate(behavior);
            }

            if (!isActivationValid(context, heldSlot, worldId)) {
                return;
            }

            if (ability.consumeItem() > 0) {
                ItemStack current = player.getInventory().getItemInMainHand();

                if (current.getAmount() < ability.consumeItem()) {
                    return;
                }

                consume(abilityContext, current, ability.consumeItem());
            }

            startCooldown(key, ability.cooldownSeconds());
            execute(abilityContext, ability);

            return;
        }

        if (failure != null && context.trigger().isClick()) {
            player.sendMessage(ChatColor.RED + failure);
        }
    }

    private boolean isActivationValid(ItemBehaviorContext context, int heldSlot, UUID worldId) {
        var player = context.player();

        if (!plugin.isEnabled() || !player.isOnline() || player.isDead() || player.getGameMode() != GameMode.SURVIVAL) {
            return false;
        }

        if (!player.getWorld().getUID().equals(worldId)) {
            return false;
        }

        if (items.getItem(context.item().id()).orElse(null) != context.item()) {
            return false;
        }

        if (!items.canUse(player, context.item())) {
            return false;
        }

        ItemTrigger trigger = context.trigger();

        if (trigger.isClick()) {
            if (player.getInventory().getHeldItemSlot() != heldSlot) {
                return false;
            }

            if (!(context.sourceEvent() instanceof PlayerInteractEvent event)) {
                return false;
            }

            boolean airInteraction = event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_AIR;

            if (!airInteraction && (event.useInteractedBlock() == Event.Result.DENY || event.useItemInHand() == Event.Result.DENY)) {
                return false;
            }

            ItemStack current = player.getInventory().getItemInMainHand();

            return items.isCustomItem(current, context.item().id()) && current.equals(context.stack());
        }

        if (context.sourceEvent() instanceof Cancellable event && event.isCancelled()) {
            return false;
        }

        if (trigger.requiresEquippedItem()) {
            if (context.slot() == EquipmentSlot.HAND && player.getInventory().getHeldItemSlot() != heldSlot) {
                return false;
            }

            ItemStack equipped = player.getInventory().getItem(context.slot());

            return items.isCustomItem(equipped, context.item().id());
        }

        return items.identify(context.stack()).orElse(null) == context.item();
    }

    private void consume(ItemBehaviorContext context, ItemStack current, int amount) {
        if (amount == 0) {
            return;
        }

        int remaining = current.getAmount() - amount;

        if (remaining <= 0) {
            context.player().getInventory().setItemInMainHand(null);
            return;
        }

        ItemStack replacement = current.clone();

        replacement.setAmount(remaining);

        context.player().getInventory().setItemInMainHand(replacement);
    }

    private void execute(ItemBehaviorContext context, ItemAbility ability) {
        for (var behavior : ability.behaviors()) {
            var player = context.player();

            if (!player.isOnline() || player.isDead() || player.getGameMode() != GameMode.SURVIVAL || !items.canUse(player, context.item())
                    || items.getItem(context.item().id()).orElse(null) != context.item()) {
                break;
            }

            try {
                items.executeBehavior(context, behavior);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Failed behavior " + behavior.type().id() + " in ability "
                        + ability.id() + " for item " + context.item().id(), e);
            }
        }
    }

    private long remainingNanos(CooldownKey key, long now) {
        Long deadline = cooldowns.get(key);

        if (deadline == null) {
            return 0L;
        }

        long remaining = deadline - now;

        if (remaining <= 0L) {
            cooldowns.remove(key);
            return 0L;
        }

        return remaining;
    }

    private void startCooldown(CooldownKey key, int seconds) {
        if (seconds == 0) {
            return;
        }

        cooldowns.put(key, System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds));
    }

    private void cleanupExpiredCooldowns(long now) {
        if (now - lastCleanup < TimeUnit.MINUTES.toNanos(1)) {
            return;
        }

        cooldowns.values().removeIf(deadline -> deadline - now <= 0L);

        lastCleanup = now;
    }

    public void cancelPending(UUID playerId) {
        pending.keySet().removeIf(key -> key.playerId().equals(playerId));
    }

    public void shutdown() {
        pending.clear();
        cooldowns.clear();
        activating = false;
    }

    public boolean isActivating() {
        return activating;
    }

    private record CooldownKey(UUID playerId, NamespacedKey itemId, String abilityId) {
    }

    private record ActivationKey(UUID playerId, NamespacedKey itemId, ItemTrigger trigger, EquipmentSlot slot) {
    }
}