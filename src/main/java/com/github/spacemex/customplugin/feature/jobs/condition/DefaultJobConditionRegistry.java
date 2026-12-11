package com.github.spacemex.customplugin.feature.jobs.condition;

import com.github.spacemex.customplugin.api.jobs.action.JobActionType;
import com.github.spacemex.customplugin.api.jobs.condition.JobCondition;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionFactory;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionRegistry;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionType;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class DefaultJobConditionRegistry implements JobConditionRegistry {

    private final Map<NamespacedKey, RegisteredCondition> conditions = new LinkedHashMap<>();

    @Override
    public <E extends Event> void register(Plugin owner, JobConditionType<E> type, JobConditionFactory<E> factory) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(type);
        Objects.requireNonNull(factory);

        if (conditions.containsKey(type.id())) {
            throw new IllegalArgumentException("Condition already registered: " + type.id());
        }

        JobConditionFactory<Event> wrappedFactory = value -> {
            JobCondition<E> condition = Objects.requireNonNull(factory.create(value), "Condition factory returned null");

            return ((context, event) -> condition.test(context, type.eventType().cast(event)));
        };

        conditions.put(type.id(), new RegisteredCondition(owner, type, wrappedFactory));
    }

    @Override
    public boolean unregister(Plugin owner, NamespacedKey id) {
        requireMainThread();

        RegisteredCondition registered = conditions.get(id);

        if (registered == null || registered.owner() != owner) {
            return false;
        }

        conditions.remove(id);
        return true;
    }

    @Override
    public boolean isRegistered(NamespacedKey id) {
        return conditions.containsKey(id);
    }

    @Override
    public Collection<JobConditionType<?>> getTypes() {
        return conditions.values().stream().<JobConditionType<?>>map(RegisteredCondition::type).toList();
    }

    @Override
    public <E extends Event> JobCondition<E> compile(NamespacedKey conditionId, JobActionType<E> action, Object value) {
        requireMainThread();

        Objects.requireNonNull(conditionId);
        Objects.requireNonNull(action);

        RegisteredCondition registered = conditions.get(conditionId);

        if (registered == null) {
            throw new IllegalArgumentException("Unknow condition: " + conditionId);
        }

        if (!registered.type().eventType().isAssignableFrom(action.eventType())) {
            throw new IllegalArgumentException("Condition " + conditionId + " is incompatible with action " + action.id());
        }

        JobCondition<Event> compiled = registered.factory().create(value);

        return ((context, event) -> {
            requireMainThread();

            if (conditions.get(conditionId) != registered || !registered.owner().isEnabled()) {
                throw new IllegalStateException("Condition is no longer available: " + conditionId);
            }

            if (!context.actionId().equals(action.id())) {
                return false;
            }

            if (!action.eventType().isInstance(event)) {
                return false;
            }

            return compiled.test(context, event);
        });
    }

    public void unregisterAll(Plugin owner) {
        requireMainThread();

        conditions.values().removeIf(registered -> registered.owner() == owner);
    }

    public void shutdown() {
        conditions.clear();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Conditions must be managed on the server thread");
        }
    }

    private record RegisteredCondition(Plugin owner, JobConditionType<?> type, JobConditionFactory<Event> factory) {}
}
