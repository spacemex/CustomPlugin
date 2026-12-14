package com.github.spacemex.customplugin.api.items.condition;

import org.bukkit.NamespacedKey;

import java.util.Objects;

public record ItemConditionType<T>(NamespacedKey id, Class<T> valueType) {

    public ItemConditionType {
        Objects.requireNonNull(id);
        Objects.requireNonNull(valueType);
    }
}