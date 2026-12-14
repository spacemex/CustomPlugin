package com.github.spacemex.customplugin.api.items.behavior;

import com.github.spacemex.customplugin.api.items.CustomItem;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public record ItemBehaviorContext(Player player, CustomItem item, ItemStack stack, ItemTrigger trigger,
                                  Event sourceEvent,
                                  EquipmentSlot hand) {

    public ItemBehaviorContext {
        Objects.requireNonNull(player);
        Objects.requireNonNull(item);
        Objects.requireNonNull(stack);
        Objects.requireNonNull(trigger);
        Objects.requireNonNull(sourceEvent);

        stack = stack.clone();
    }

    @Override
    public ItemStack stack() {
        return stack.clone();
    }
}