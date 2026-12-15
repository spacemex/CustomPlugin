package com.github.spacemex.customplugin.api.items.behavior;

import com.github.spacemex.customplugin.api.items.CustomItem;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;

public record ItemBehaviorContext(Player player, CustomItem item, ItemStack stack, ItemTrigger trigger,
                                  Event sourceEvent,
                                  EquipmentSlot hand, String abilityId) {

    public ItemBehaviorContext {
        Objects.requireNonNull(player);
        Objects.requireNonNull(item);
        Objects.requireNonNull(stack);
        Objects.requireNonNull(trigger);
        Objects.requireNonNull(sourceEvent);

        stack = stack.clone();
    }

    public ItemBehaviorContext(Player player, CustomItem item, ItemStack stack, ItemTrigger trigger, Event sourceEvent, EquipmentSlot hand) {
        this(player, item, stack, trigger, sourceEvent, hand, null);
    }

    public boolean isAbility() {
        return abilityId != null;
    }

    public ItemBehaviorContext withAbility(String abilityId) {
        return new ItemBehaviorContext(player, item, stack, trigger, sourceEvent, hand, Objects.requireNonNull(abilityId));
    }

    @Override
    public ItemStack stack() {
        return stack.clone();
    }

    public EquipmentSlot slot() {
        return hand;
    }

    public Optional<Entity> target() {
        if (trigger == ItemTrigger.DAMAGE_TAKEN && sourceEvent instanceof EntityDamageEvent event) {
            return Optional.ofNullable(event.getDamageSource().getCausingEntity());
        }

        if (sourceEvent instanceof EntityDamageByEntityEvent event) {
            return Optional.of(event.getEntity());
        }

        if (sourceEvent instanceof EntityDeathEvent event) {
            return Optional.of(event.getEntity());
        }

        if (sourceEvent instanceof ProjectileHitEvent event) {
            return Optional.ofNullable(event.getHitEntity());
        }

        return Optional.empty();
    }

    public OptionalDouble damage() {
        if (sourceEvent instanceof EntityDamageEvent event) {
            return OptionalDouble.of(event.getFinalDamage());
        }

        return OptionalDouble.empty();
    }
}