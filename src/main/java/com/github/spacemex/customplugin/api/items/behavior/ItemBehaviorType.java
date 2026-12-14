package com.github.spacemex.customplugin.api.items.behavior;

import org.bukkit.NamespacedKey;

import java.util.Objects;
import java.util.Set;

public record ItemBehaviorType<T>(NamespacedKey id, Class<T> valueType, Set<ItemTrigger> supportedTriggers) {

    public ItemBehaviorType {
        Objects.requireNonNull(id);
        Objects.requireNonNull(valueType);

        supportedTriggers = Set.copyOf(supportedTriggers);

        if (supportedTriggers.isEmpty()) {
            throw new IllegalArgumentException("Behavior must support at least one trigger");
        }
    }

    public boolean supports(ItemTrigger trigger) {
        return supportedTriggers.contains(trigger);
    }
}