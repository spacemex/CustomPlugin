package com.github.spacemex.customplugin.api.jobs.event;

import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;

import java.util.Objects;
import java.util.UUID;

public abstract class JobEvent extends Event {

    private final UUID playerId;
    private final NamespacedKey jobId;

    protected JobEvent(UUID playerId, NamespacedKey jobId) {
        this.playerId = Objects.requireNonNull(playerId);
        this.jobId = Objects.requireNonNull(jobId);
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public NamespacedKey getJobId() {
        return jobId;
    }
}
