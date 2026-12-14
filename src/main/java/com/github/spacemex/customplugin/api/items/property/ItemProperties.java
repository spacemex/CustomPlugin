package com.github.spacemex.customplugin.api.items.property;

import org.bukkit.NamespacedKey;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record ItemProperties(Map<NamespacedKey, ItemProperty<?>> values) {

    public ItemProperties {
        Objects.requireNonNull(values);

        for (var entry : values.entrySet()) {
            Objects.requireNonNull(entry.getKey());
            Objects.requireNonNull(entry.getValue());

            if (!entry.getKey().equals(entry.getValue().type().id())) {
                throw new IllegalArgumentException("Property identifier mismatch: " + entry.getKey());
            }
        }

        values = Map.copyOf(values);
    }

    public static ItemProperties empty() {
        return new ItemProperties(Map.of());
    }

    public static ItemProperties of(ItemProperty<?>... properties) {
        Map<NamespacedKey, ItemProperty<?>> values = new LinkedHashMap<>();

        for (ItemProperty<?> property : properties) {
            Objects.requireNonNull(property);
            var previous = values.putIfAbsent(property.type().id(), property);

            if (previous != null) {
                throw new IllegalArgumentException("Duplicate item property: " + property.type().id());
            }
        }

        return new ItemProperties(values);
    }

    public <T> Optional<T> get(ItemPropertyType<T> type) {
        ItemProperty<?> property = values.get(type.id());

        if (property == null) {
            return Optional.empty();
        }

        if (!property.type().equals(type)) {
            throw new IllegalArgumentException("Property type mismatch: " + type.id());
        }

        return Optional.of(type.valueType().cast(property.value()));
    }

    public <T> T getOrDefault(ItemPropertyType<T> type, T fallback) {
        return get(type).orElse(fallback);
    }

    public boolean contains(NamespacedKey id) {
        return values.containsKey(id);
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }
}