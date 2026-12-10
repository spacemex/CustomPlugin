package com.github.spacemex.customplugin.api.jobs.reward;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;

/**
 * All operations must run on the server thread.
 */
public interface JobRewardRegistry {

    <T> void register(Plugin owner, JobRewardType<T> type, JobRewardHandler<T> handler,
                      JobRewardDeserializer<T> deserializer);

    JobReward<?> deserialize(NamespacedKey id, Object value);

    boolean unregister(Plugin owner, NamespacedKey id);

    boolean isRegistered(NamespacedKey id);

    Collection<JobRewardType<?>> getTypes();
}
