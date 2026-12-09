package com.github.spacemex.customplugin.api.jobs.action;

import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;

import java.util.Objects;

public record JobActionType<E extends Event>(NamespacedKey id, Class<E> eventType) {

    public JobActionType {
        Objects.requireNonNull(id);
        Objects.requireNonNull(eventType);
    }
}
