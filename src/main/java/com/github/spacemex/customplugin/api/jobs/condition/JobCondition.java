package com.github.spacemex.customplugin.api.jobs.condition;

import org.bukkit.event.Event;

@FunctionalInterface
public interface JobCondition<E extends Event> {

    /**
     * Determines whether an action qualifies for rewards.
     * <p>
     * Conditions should not modify the player, event, world
     * or job progression
     */
    boolean test(JobConditionContext context, E event);

    default JobCondition<E> and(JobCondition<E> other) {
        return (context, event) -> test(context, event) && other.test(context, event);
    }

    default JobCondition<E> or(JobCondition<E> other) {
        return (context, event) -> test(context, event) || other.test(context, event);
    }

    default JobCondition<E> negate() {
        return (context, event) -> !test(context, event);
    }
}
