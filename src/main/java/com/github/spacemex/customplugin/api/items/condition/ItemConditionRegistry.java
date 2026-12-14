package com.github.spacemex.customplugin.api.items.condition;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * All operations must run on the server thread.
 */
public interface ItemConditionRegistry {

    <T> void register(Plugin owner, ItemConditionType<T> type, Function<Object, T> deserializer, Consumer<T> validator, BiPredicate<ItemBehaviorContext, T> predicate);

    boolean unregister(Plugin owner, NamespacedKey id);

    boolean isRegistered(NamespacedKey id);

    Collection<ItemConditionType<?>> getTypes();

    ItemCondition<?> deserialize(NamespacedKey id, Object value);

    void validate(ItemCondition<?> condition);

    boolean test(ItemBehaviorContext context, ItemCondition<?> condition);
}