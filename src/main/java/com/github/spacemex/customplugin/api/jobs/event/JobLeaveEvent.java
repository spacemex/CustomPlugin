package com.github.spacemex.customplugin.api.jobs.event;

import com.github.spacemex.customplugin.api.jobs.JobProgress;
import org.bukkit.NamespacedKey;
import org.bukkit.event.HandlerList;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public final class JobLeaveEvent extends JobEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final JobProgress progress;

    public JobLeaveEvent(UUID playerId, NamespacedKey jobId, JobProgress progress) {
        super(playerId, jobId);

        this.progress = progress;
    }

    public JobProgress getProgress() {
        return progress;
    }

    @Override
    public @NonNull HandlerList getHandlers() {
        return  HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
