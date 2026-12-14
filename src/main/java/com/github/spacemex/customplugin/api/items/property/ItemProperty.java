package com.github.spacemex.customplugin.api.items.property;

import java.util.Objects;

public record ItemProperty<T>(ItemPropertyType<T> type, T value) {

    public ItemProperty {
        Objects.requireNonNull(type);
        Objects.requireNonNull(value);

        if (!type.valueType().isInstance(value)) {
            throw new IllegalArgumentException("Invalid value type for property: " + type.id());
        }
    }

    public static <T> ItemProperty<T> of(ItemPropertyType<T> type, T value) {
        return new ItemProperty<>(type, value);
    }
}