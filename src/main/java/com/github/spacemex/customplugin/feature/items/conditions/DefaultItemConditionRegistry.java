package com.github.spacemex.customplugin.feature.items.condition;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import com.github.spacemex.customplugin.api.items.condition.ItemCondition;
import com.github.spacemex.customplugin.api.items.condition.ItemConditionRegistry;
import com.github.spacemex.customplugin.api.items.condition.ItemConditionType;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;

public final class DefaultItemConditionRegistry implements ItemConditionRegistry {

    private final Map<NamespacedKey, RegisteredCondition<?>> conditions = new LinkedHashMap<>();

    @Override
    public <T> void register(Plugin owner, ItemConditionType<T> type, Function<Object, T> deserializer, Consumer<T> validator, BiPredicate<ItemBehaviorContext, T> predicate) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(type);
        Objects.requireNonNull(deserializer);
        Objects.requireNonNull(validator);
        Objects.requireNonNull(predicate);

        if (!owner.isEnabled()) {
            throw new IllegalStateException("Condition provider is disabled");
        }

        if (conditions.containsKey(type.id())) {
            throw new IllegalArgumentException("Item condition already registered: " + type.id());
        }

        conditions.put(type.id(), new RegisteredCondition<>(owner, type, deserializer, validator, predicate));
    }

    @Override
    public boolean unregister(Plugin owner, NamespacedKey id) {
        requireMainThread();
        var registered = conditions.get(id);

        if (registered == null || registered.owner() != owner) {
            return false;
        }

        conditions.remove(id);

        return true;
    }

    public void unregisterAll(Plugin owner) {
        requireMainThread();
        conditions.values().removeIf(condition -> condition.owner() == owner);
    }

    @Override
    public boolean isRegistered(NamespacedKey id) {
        requireMainThread();
        var registered = conditions.get(id);
        return registered != null && registered.owner().isEnabled();
    }

    @Override
    public Collection<ItemConditionType<?>> getTypes() {
        requireMainThread();
        return conditions.values().stream().filter(entry -> entry.owner().isEnabled())
                .<ItemConditionType<?>>map(RegisteredCondition::type).toList();
    }

    @Override
    public ItemCondition<?> deserialize(NamespacedKey id, Object value) {
        requireMainThread();
        return requireRegistration(id).deserialize(value);
    }

    @Override
    public void validate(ItemCondition<?> condition) {
        requireMainThread();
        requireRegistration(condition.type().id()).validate(condition);
    }

    @Override
    public boolean test(ItemBehaviorContext context, ItemCondition<?> condition) {
        requireMainThread();
        var registered = conditions.get(condition.type().id());

        if (registered == null || !registered.owner().isEnabled() || !registered.type().equals(condition.type())) {
            return false;
        }

        return registered.test(context, condition);
    }

    private RegisteredCondition<?> requireRegistration(NamespacedKey id) {
        var registered = conditions.get(id);

        if (registered == null) {
            throw new IllegalArgumentException("Unknown item condition: " + id);
        }

        if (!registered.owner().isEnabled()) {
            throw new IllegalStateException("Condition provider is disabled: " + id);
        }

        return registered;
    }

    public void shutdown() {
        requireMainThread();
        conditions.clear();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Item conditions must run on the server thread");
        }
    }

    private record RegisteredCondition<T>(Plugin owner, ItemConditionType<T> type, Function<Object, T> deserializer,
                                          Consumer<T> validator, BiPredicate<ItemBehaviorContext, T> predicate) {
        ItemCondition<T> deserialize(Object raw) {
            T value = Objects.requireNonNull(deserializer.apply(raw));
            ItemCondition<T> condition = ItemCondition.of(type, value);

            validator.accept(value);

            return condition;
        }

        void validate(ItemCondition<?> condition) {
            if (!type.equals(condition.type())) {
                throw new IllegalArgumentException("Condition type mismatch: " + type.id());
            }

            validator.accept(type.valueType().cast(condition.value()));
        }

        boolean test(ItemBehaviorContext context, ItemCondition<?> condition) {
            return predicate.test(context, type.valueType().cast(condition.value()));
        }
    }
}