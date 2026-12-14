package com.github.spacemex.customplugin.api.items.behavior;

import java.util.Objects;

public record ItemBehavior<T>(ItemBehaviorType<T> type, ItemTrigger trigger, T value) {

    public ItemBehavior {
        Objects.requireNonNull(type);
        Objects.requireNonNull(trigger);
        Objects.requireNonNull(value);

        if (!type.valueType().isInstance(value)) {
            throw new IllegalArgumentException("Invalid behavior value type: " + type.id());
        }

        if (!type.supports(trigger)) {
            throw new IllegalArgumentException("Behavior " + type.id() + " does not support " + trigger);
        }
    }

    public static <T> ItemBehavior<T> of(ItemBehaviorType<T> type, ItemTrigger trigger, T value) {
        return new ItemBehavior<>(type, trigger, value);
    }
}