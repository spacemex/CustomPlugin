package com.github.spacemex.customplugin.api.items.property;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * All operations must run on the server thread.
 */
public interface ItemPropertyRegistry {

    <T> void register(Plugin owner, ItemPropertyType<T> type, Function<Object, T> deserializer, Consumer<T> validator);

    boolean unregister(Plugin owner, NamespacedKey id);

    boolean isRegistered(NamespacedKey id);

    Collection<ItemPropertyType<?>> getTypes();

    ItemProperty<?> deserialize(NamespacedKey id, Object value);

    void validate(ItemProperty<?> property);

    default <T> void register(Plugin owner, ItemPropertyType<T> type, Function<Object, T> deserializer) {
        register(owner, type, deserializer, value -> {
        });
    }
}