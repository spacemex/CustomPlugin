package com.github.spacemex.customplugin.api.items.property;

import org.bukkit.NamespacedKey;

import java.util.Objects;

public record ItemPropertyType<T>(NamespacedKey id, Class<T> valueType) {

    public ItemPropertyType {
        Objects.requireNonNull(id);
        Objects.requireNonNull(valueType);
    }
}