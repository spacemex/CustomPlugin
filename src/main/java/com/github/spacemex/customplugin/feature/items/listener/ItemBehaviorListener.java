package com.github.spacemex.customplugin.feature.items.listener;

import com.github.spacemex.customplugin.api.items.CustomItem;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import com.github.spacemex.customplugin.api.items.behavior.ItemTrigger;
import com.github.spacemex.customplugin.api.items.event.CustomItemTriggerEvent;
import com.github.spacemex.customplugin.api.items.event.ItemEquipmentTickEvent;
import com.github.spacemex.customplugin.feature.items.ability.ItemAbilityDispatcher;
import com.github.spacemex.customplugin.feature.items.runtime.DefaultCustomItemsService;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public final class ItemBehaviorListener implements Listener {

    private final Plugin plugin;
    private final DefaultCustomItemsService items;
    private final ItemAbilityDispatcher abilityDispatcher;
    private final Set<UUID> executing = new HashSet<>();
    private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final List<EquipmentSlot> HAND_SLOTS = List.of(EquipmentSlot.HAND, EquipmentSlot.OFF_HAND);
    private static final int MAX_TRACKED_PROJECTILES = 4096;
    private static final long PROJECTILE_LIFETIME = TimeUnit.MINUTES.toNanos(2);
    private static final long DAMAGE_HISTORY_LIFETIME = TimeUnit.SECONDS.toNanos(5);
    private final LinkedHashMap<UUID, Shot> projectiles = new LinkedHashMap<>();
    private final Map<EntityDamageEvent, ItemBehaviorListener.DamageAttribution> attacks = new WeakHashMap<>();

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
        if (abilityDispatcher.isActivating() || event.getFinalDamage() <= 0.0) {
            return;
        }

        Attack attack;

        ItemTrigger trigger;

        if (event.getDamager() instanceof Player player) {
            if (event.getCause() != DamageCause.ENTITY_ATTACK && event.getCause() != DamageCause.ENTITY_SWEEP_ATTACK) {
                return;
            }

            attack = captureAttack(player, player.getInventory().getItemInMainHand(), EquipmentSlot.HAND);

            trigger = ItemTrigger.ENTITY_DAMAGE;

        } else if (event.getDamager() instanceof Projectile projectile) {
            if (event.getCause() != DamageCause.PROJECTILE) {
                return;
            }

            Shot shot = getShot(projectile);

            if (shot == null) {
                return;
            }

            attack = shot.attack();
            trigger = ItemTrigger.PROJECTILE_DAMAGE;

        } else {
            return;
        }

        if (attack == null) {
            return;
        }

        if (event.getEntity() instanceof LivingEntity) {
            attacks.put(event, new DamageAttribution(attack, event.getDamager().getUniqueId(), System.nanoTime()));
        }

        dispatchAttributed(attack, trigger, event);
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
        UUID playerId = event.getPlayer().getUniqueId();
        abilityDispatcher.cancelPending(playerId);
        projectiles.values().removeIf(shot -> shot.attack().playerId().equals(playerId));
        attacks.values().removeIf(attack -> attack.attack().playerId().equals(playerId));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShootBow(EntityShootBowEvent event) {
        if (abilityDispatcher.isActivating()) {
            return;
        }

        if (!(event.getEntity() instanceof Player player) || !(event.getProjectile() instanceof Projectile projectile)) {
            return;
        }

        Attack attack = captureAttack(player, event.getBow(), event.getHand());

        if (attack == null) {
            return;
        }

        if (projectiles.size() >= MAX_TRACKED_PROJECTILES) {
            projectiles.pollFirstEntry();
        }

        projectiles.put(projectile.getUniqueId(), new Shot(attack, System.nanoTime() + PROJECTILE_LIFETIME, false));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onProjectileHit(ProjectileHitEvent event) {
        if (abilityDispatcher.isActivating()) {
            return;
        }

        Projectile projectile = event.getEntity();
        Shot shot = getShot(projectile);

        if (shot == null || shot.hitReported()) {
            return;
        }

        projectiles.put(projectile.getUniqueId(), new Shot(shot.attack(), shot.expiresAt(), true));

        dispatchAttributed(shot.attack(), ItemTrigger.PROJECTILE_HIT, event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity victim = event.getEntity();

        if (victim instanceof Player player) {
            abilityDispatcher.cancelPending(player.getUniqueId());
        }

        if (abilityDispatcher.isActivating()) {
            return;
        }

        EntityDamageEvent lastDamage = victim.getLastDamageCause();

        if (lastDamage == null || lastDamage.isCancelled()) {
            return;
        }

        ItemBehaviorListener.DamageAttribution attribution = attacks.remove(lastDamage);

        if (attribution == null) {
            return;
        }

        if (System.nanoTime() - attribution.recordedAt() > DAMAGE_HISTORY_LIFETIME) {
            return;
        }

        Attack attack = attribution.attack();

        var killer = victim.getKiller();
        var source = event.getDamageSource();

        var direct = source.getDirectEntity();
        var causing = source.getCausingEntity();

        if (killer == null || direct == null || causing == null) {
            return;
        }

        if (!killer.getUniqueId().equals(attack.playerId()) || !causing.getUniqueId().equals(attack.playerId())
                || !direct.getUniqueId().equals(attribution.directEntityId())) {
            return;
        }

        dispatchAttributed(attack, ItemTrigger.ENTITY_KILL, event);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageTaken(EntityDamageEvent event) {
        if (abilityDispatcher.isActivating() || !(event.getEntity() instanceof Player player) || event.getFinalDamage() <= 0.0) {
            return;
        }

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            dispatch(player, player.getInventory().getItem(slot), ItemTrigger.DAMAGE_TAKEN, event, slot);
        }
    }

    public void shutdown() {
        abilityDispatcher.shutdown();
        executing.clear();
        projectiles.clear();
        attacks.clear();
    }

    private void dispatch(Player player, ItemStack stack, ItemTrigger trigger, Event sourceEvent, EquipmentSlot hand) {
        dispatch(player, stack, trigger, sourceEvent, hand, null);
    }

    private void dispatch(Player player, ItemStack stack, ItemTrigger trigger, Event sourceEvent, EquipmentSlot hand, CustomItem expectedDefinition) {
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

        if (expectedDefinition != null && expectedDefinition != definition) {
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

    private Attack captureAttack(Player player, ItemStack stack, EquipmentSlot slot) {
        if (!player.isOnline() || player.isDead() || player.getGameMode() != GameMode.SURVIVAL) {
            return null;
        }

        CustomItem definition = items.identify(stack).orElse(null);

        if (definition == null || !items.canUse(player, definition)) {
            return null;
        }

        return new Attack(player.getUniqueId(), definition, stack, slot);
    }

    private void dispatchAttributed(Attack attack, ItemTrigger trigger, EntityEvent event) {
        Player player = Bukkit.getPlayer(attack.playerId());

        if (player == null || !player.getWorld().equals(event.getEntity().getWorld())) {
            return;
        }

        dispatch(player, attack.stack(), trigger, event, attack.slot(), attack.item());
    }

    private Shot getShot(Projectile projectile) {
        UUID projectileId = projectile.getUniqueId();
        Shot shot = projectiles.get(projectileId);

        if (shot == null) {
            return null;
        }

        if (shot.expiresAt() - System.nanoTime() <= 0L) {
            projectiles.remove(projectileId);
            return null;
        }

        if (!(projectile.getShooter() instanceof Player shooter) || !shooter.getUniqueId().equals(shot.attack().playerId())) {
            return null;
        }

        return shot;
    }

    public void sampleEquipment() {
        long now = System.nanoTime();

        projectiles.values().removeIf(shot -> shot.expiresAt() - now <= 0L);

        attacks.values().removeIf(attack -> now - attack.recordedAt() > DAMAGE_HISTORY_LIFETIME);

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.isDead() || player.getGameMode() != GameMode.SURVIVAL) {
                continue;
            }

            ItemEquipmentTickEvent event = new ItemEquipmentTickEvent(player);

            for (EquipmentSlot slot : HAND_SLOTS) {
                dispatch(player, player.getInventory().getItem(slot), ItemTrigger.HELD_TICK, event, slot);
            }

            for (EquipmentSlot slot : ARMOR_SLOTS) {
                dispatch(player, player.getInventory().getItem(slot), ItemTrigger.EQUIPPED_TICK, event, slot);
            }
        }
    }

    private record Attack(UUID playerId, CustomItem item, ItemStack stack, EquipmentSlot slot) {
        private Attack {
            stack = stack.clone();
        }
    }

    private record Shot(Attack attack, long expiresAt, boolean hitReported) {
    }

    private record DamageAttribution(Attack attack, UUID directEntityId, long recordedAt) {
    }
}