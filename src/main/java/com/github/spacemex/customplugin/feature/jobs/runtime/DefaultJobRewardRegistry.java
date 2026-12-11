package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.reward.*;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

public final class DefaultJobRewardRegistry implements JobRewardRegistry {

    private final Map<NamespacedKey, RegisteredReward> rewards = new LinkedHashMap<>();

    @Override
    public <T> void register(Plugin owner, JobRewardType<T> type, JobRewardHandler<T> handler,
                             JobRewardDeserializer<T> deserializer) {
        Objects.requireNonNull(deserializer);
        registerInternal(owner, type, handler, deserializer);
    }

    @Override
    public JobReward<?> deserialize(NamespacedKey id, Object value) {
        requireMainThread();

        RegisteredReward registered = rewards.get(id);

        if (registered == null) {
            throw new IllegalArgumentException("Unknown reward type: " + id);
        }

        if (registered.deserializer() == null) {
            throw new IllegalArgumentException("Reward does not support YAML configuration: " + id);
        }

        if (!registered.owner().isEnabled()) {
            throw new IllegalStateException("Reward provider is disabled: " + id);
        }

        return registered.deserializer().apply(value);
    }

    @Override
    public boolean unregister(Plugin owner, NamespacedKey id) {
        requireMainThread();
        RegisteredReward registered = rewards.get(id);

        if (registered == null || registered.owner() != owner) {
            return false;
        }

        rewards.remove(id);
        return true;
    }

    @Override
    public boolean isRegistered(NamespacedKey id) {
        return rewards.containsKey(id);
    }

    @Override
    public Collection<JobRewardType<?>> getTypes() {
        return rewards.values().stream().<JobRewardType<?>>map(RegisteredReward::type).toList();
    }

    public void grant(JobRewardContext context, JobReward<?> reward) {
        requireMainThread();
        RegisteredReward registered = rewards.get(reward.type().id());

        if (registered == null) {
            throw new IllegalArgumentException("Unknown reward type: " + reward.type().id());
        }

        if (!registered.type().equals(reward.type())) {
            throw new IllegalArgumentException("Reward type mismatch: " + reward.type().id());
        }

        if (!registered.owner().isEnabled()) {
            throw new IllegalStateException("Reward provider is disabled: " + reward.type().id());
        }

        registered.handler().accept(context, reward.value());
    }

    public void unregisterAll(Plugin owner) {
        requireMainThread();
        rewards.values().removeIf(reward -> reward.owner() == owner);
    }

    public void shutdown() {
        rewards.clear();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Rewards must be managed on the server thread");
        }
    }

    private <T> void registerInternal(Plugin owner, JobRewardType<T> type, JobRewardHandler<T> handler,
                                      JobRewardDeserializer<T> deserializer) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(type);
        Objects.requireNonNull(handler);

        if (rewards.containsKey(type.id())) {
            throw new IllegalArgumentException("Reward type already registered: " + type.id());
        }

        Function<Object, JobReward<?>> decoder = deserializer == null ? null : value ->
                JobReward.of(type, deserializer.deserialize(value));

        rewards.put(type.id(), new RegisteredReward(owner, type, (context, value) ->
                handler.grant(context, type.valueType().cast(value)), decoder));
    }

    private record RegisteredReward(Plugin owner, JobRewardType<?> type, BiConsumer<JobRewardContext, Object> handler,
                                    Function<Object, JobReward<?>> deserializer) {}
}