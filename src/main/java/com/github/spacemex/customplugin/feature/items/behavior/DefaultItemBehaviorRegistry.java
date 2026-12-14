package com.github.spacemex.customplugin.feature.items.behavior;

import com.github.spacemex.customplugin.api.items.behavior.*;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class DefaultItemBehaviorRegistry implements ItemBehaviorRegistry {

    private final Map<NamespacedKey, RegisteredBehavior<?>> behaviors = new LinkedHashMap<>();

    @Override
    public <T> void register(Plugin owner, ItemBehaviorType<T> type, Function<Map<String, Object>, T> deserializer,
                             Consumer<T> validator, BiConsumer<ItemBehaviorContext, T> handler) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(type);
        Objects.requireNonNull(deserializer);
        Objects.requireNonNull(validator);
        Objects.requireNonNull(handler);

        if (!owner.isEnabled()) {
            throw new IllegalStateException("Behavior provider is disabled");
        }

        if (behaviors.containsKey(type.id())) {
            throw new IllegalArgumentException("Behavior already registered: " + type.id());
        }

        behaviors.put(type.id(), new RegisteredBehavior<>(owner, type, deserializer, validator, handler));
    }

    @Override
    public boolean unregister(Plugin owner, NamespacedKey id) {
        requireMainThread();
        var registered = behaviors.get(id);

        if (registered == null || registered.owner() != owner) {
            return false;
        }

        behaviors.remove(id);

        return true;
    }

    public void unregisterAll(Plugin owner) {
        requireMainThread();
        behaviors.values().removeIf(behavior -> behavior.owner() == owner);
    }

    @Override
    public boolean isRegistered(NamespacedKey id) {
        requireMainThread();
        var registered = behaviors.get(id);
        return registered != null && registered.owner().isEnabled();
    }

    @Override
    public Collection<ItemBehaviorType<?>> getTypes() {
        requireMainThread();
        return behaviors.values().stream()
                .filter(entry -> entry.owner().isEnabled()).<ItemBehaviorType<?>>map(RegisteredBehavior::type).toList();
    }

    @Override
    public ItemBehavior<?> deserialize(NamespacedKey id, ItemTrigger trigger, Map<String, Object> parameters) {
        requireMainThread();
        return requireRegistration(id).deserialize(trigger, Map.copyOf(parameters));
    }

    @Override
    public void validate(ItemBehavior<?> behavior) {
        requireMainThread();
        requireRegistration(behavior.type().id()).validate(behavior);
    }

    public void execute(ItemBehaviorContext context, ItemBehavior<?> behavior) {
        requireMainThread();

        var registered = behaviors.get(behavior.type().id());

        if (registered == null || !registered.owner().isEnabled()) {
            return;
        }

        if (context.trigger() != behavior.trigger()) {
            return;
        }

        registered.execute(context, behavior);
    }

    private RegisteredBehavior<?> requireRegistration(NamespacedKey id) {
        var registered = behaviors.get(id);

        if (registered == null) {
            throw new IllegalArgumentException("Unknown item behavior: " + id);
        }

        if (!registered.owner().isEnabled()) {
            throw new IllegalStateException("Behavior provider is disabled: " + id);
        }

        return registered;
    }

    public void shutdown() {
        requireMainThread();
        behaviors.clear();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Item behaviors must run on the server thread");
        }
    }

    private record RegisteredBehavior<T>(Plugin owner, ItemBehaviorType<T> type,
                                         Function<Map<String, Object>, T> deserializer,
                                         Consumer<T> validator, BiConsumer<ItemBehaviorContext, T> handler) {
        ItemBehavior<T> deserialize(ItemTrigger trigger, Map<String, Object> parameters) {
            T value = Objects.requireNonNull(deserializer.apply(parameters));
            var behavior = ItemBehavior.of(type, trigger, value);

            validator.accept(value);

            return behavior;
        }

        void validate(ItemBehavior<?> behavior) {
            if (!type.equals(behavior.type())) {
                throw new IllegalArgumentException("Behavior type mismatch: " + type.id());
            }

            validator.accept(type.valueType().cast(behavior.value()));
        }

        void execute(ItemBehaviorContext context, ItemBehavior<?> behavior) {
            if (!type.equals(behavior.type())) {
                throw new IllegalArgumentException("Behavior type mismatch: " + type.id());
            }

            if (behavior.type().requiresAbility() && !context.isAbility()) {
                return;
            }

            handler.accept(context, type.valueType().cast(behavior.value()));
        }
    }
}