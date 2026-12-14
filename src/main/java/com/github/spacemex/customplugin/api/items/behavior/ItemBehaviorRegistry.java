package com.github.spacemex.customplugin.api.items.behavior;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * All operations must run on the server thread.
 */
public interface ItemBehaviorRegistry {

    <T> void register(Plugin owner, ItemBehaviorType<T> type, Function<Map<String, Object>, T> deserializer,
                      Consumer<T> validator, BiConsumer<ItemBehaviorContext, T> handler);

    boolean unregister(Plugin owner, NamespacedKey id);

    boolean isRegistered(NamespacedKey id);

    Collection<ItemBehaviorType<?>> getTypes();

    ItemBehavior<?> deserialize(NamespacedKey id, ItemTrigger trigger, Map<String, Object> parameters);

    void validate(ItemBehavior<?> behavior);
}