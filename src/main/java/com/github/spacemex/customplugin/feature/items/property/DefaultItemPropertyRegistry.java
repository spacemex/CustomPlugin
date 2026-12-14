package com.github.spacemex.customplugin.feature.items.property;

import com.github.spacemex.customplugin.api.items.property.ItemProperty;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyRegistry;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyType;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

public final class DefaultItemPropertyRegistry implements ItemPropertyRegistry {

    private final Map<NamespacedKey, RegisteredProperty> properties = new LinkedHashMap<>();

    @Override
    public <T> void register(Plugin owner, ItemPropertyType<T> type, Function<Object, T> deserializer, Consumer<T> validator) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(type);
        Objects.requireNonNull(deserializer);
        Objects.requireNonNull(validator);

        if (!owner.isEnabled()) {
            throw new IllegalStateException("Property provider is disabled");
        }

        if (properties.containsKey(type.id())) {
            throw new IllegalArgumentException("Item property already registered: " + type.id());
        }

        Function<Object, ItemProperty<?>> decoder = raw -> {
            T value = Objects.requireNonNull(deserializer.apply(raw), "Property deserializer returned null");

            ItemProperty<T> property = ItemProperty.of(type, value);

            validator.accept(value);

            return property;
        };

        Consumer<ItemProperty<?>> checker = property -> validator.accept(type.valueType().cast(property.value()));

        properties.put(type.id(), new RegisteredProperty(owner, type, decoder, checker));
    }

    @Override
    public boolean unregister(Plugin owner, NamespacedKey id) {
        requireMainThread();
        RegisteredProperty registered = properties.get(id);

        if (registered == null || registered.owner() != owner) {
            return false;
        }
        properties.remove(id);
        return true;
    }

    public void unregisterAll(Plugin owner) {
        requireMainThread();
        properties.values().removeIf(property -> property.owner() == owner);
    }

    @Override
    public boolean isRegistered(NamespacedKey id) {
        requireMainThread();
        RegisteredProperty registered = properties.get(id);
        return registered != null && registered.owner().isEnabled();
    }

    @Override
    public Collection<ItemPropertyType<?>> getTypes() {
        requireMainThread();
        return properties.values().stream().filter(property -> property.owner().isEnabled()).<ItemPropertyType<?>>map(RegisteredProperty::type).toList();
    }

    @Override
    public ItemProperty<?> deserialize(NamespacedKey id, Object value) {
        requireMainThread();
        return requireRegistration(id).deserializer().apply(value);
    }

    @Override
    public void validate(ItemProperty<?> property) {
        requireMainThread();
        Objects.requireNonNull(property);
        RegisteredProperty registered = requireRegistration(property.type().id());

        if (!registered.type().equals(property.type())) {
            throw new IllegalArgumentException("Item property type mismatch: " + property.type().id());
        }

        registered.validator().accept(property);
    }

    private RegisteredProperty requireRegistration(NamespacedKey id) {
        RegisteredProperty registered = properties.get(id);

        if (registered == null) {
            throw new IllegalArgumentException("Unknown item property: " + id);
        }

        if (!registered.owner().isEnabled()) {
            throw new IllegalStateException("Item property provider is disabled: " + id);
        }

        return registered;
    }

    public void shutdown() {
        requireMainThread();
        properties.clear();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Item properties must be managed on the server thread");
        }
    }

    private record RegisteredProperty(Plugin owner, ItemPropertyType<?> type,
                                      Function<Object, ItemProperty<?>> deserializer,
                                      Consumer<ItemProperty<?>> validator) {
    }
}