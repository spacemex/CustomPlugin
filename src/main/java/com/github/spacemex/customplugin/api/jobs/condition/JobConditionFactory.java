package com.github.spacemex.customplugin.api.jobs.condition;

import org.bukkit.event.Event;

@FunctionalInterface
public interface JobConditionFactory<E extends Event> {

    /**
     * Compiles a configuration value into a condition.
     * <p>
     * Invalid configuration should throw IllegalArgumentException
     */
    JobCondition<E> create(Object value);
}
