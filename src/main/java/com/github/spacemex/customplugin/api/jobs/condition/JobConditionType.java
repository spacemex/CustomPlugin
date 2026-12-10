package com.github.spacemex.customplugin.api.jobs.condition;

import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;

import java.util.Objects;

public record JobConditionType<E extends Event>(NamespacedKey id, Class<E> eventType) {

    public JobConditionType {
        Objects.requireNonNull(id);
        Objects.requireNonNull(eventType);
    }
}
