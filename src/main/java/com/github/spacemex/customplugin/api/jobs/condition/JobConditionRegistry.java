package com.github.spacemex.customplugin.api.jobs.condition;

import com.github.spacemex.customplugin.api.jobs.action.JobActionType;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;

import java.util.Collection;

public interface JobConditionRegistry {

    /**
     * All operations and condition evaluations must take place on the
     * server thread
     */
    <E extends Event> void register(Plugin owner, JobConditionType<E> type, JobConditionFactory<E> factory);

    boolean unregister(Plugin owner, NamespacedKey id);

    Collection<JobConditionType<?>> getTypes();

    boolean isRegistered(NamespacedKey id);

    <E extends Event> JobCondition<E> compile(NamespacedKey conditionId, JobActionType<E> action, Object value);
}
