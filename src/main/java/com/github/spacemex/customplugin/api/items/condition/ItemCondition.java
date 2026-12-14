package com.github.spacemex.customplugin.api.items.condition;

import java.util.Objects;

public record ItemCondition<T>(ItemConditionType<T> type, T value) {

    public ItemCondition {
        Objects.requireNonNull(type);
        Objects.requireNonNull(value);

        if (!type.valueType().isInstance(value)) {
            throw new IllegalArgumentException("Invalid condition value type: " + type.id());
        }
    }

    public static <T> ItemCondition<T> of(ItemConditionType<T> type, T value) {
        return new ItemCondition<>(type, value);
    }
}