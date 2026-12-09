package com.github.spacemex.customplugin.api.jobs.event;

import com.github.spacemex.customplugin.api.jobs.JobProgress;
import org.bukkit.NamespacedKey;
import org.bukkit.event.HandlerList;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public final class JobJoinEvent extends JobEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final JobProgress progress;
    private final boolean rejoining;

    public JobJoinEvent(UUID playerId, NamespacedKey jobId, JobProgress progress, boolean rejoining) {
        super(playerId, jobId);

        this.progress = progress;
        this.rejoining = rejoining;
    }

    public JobProgress getProgress() {
        return progress;
    }

    public boolean isRejoining() {
        return rejoining;
    }

    @Override
    public @NonNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
