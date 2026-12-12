package com.github.spacemex.customplugin.api.jobs.event;

import com.github.spacemex.customplugin.api.jobs.JobProgress;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdminOperation;
import org.bukkit.NamespacedKey;
import org.bukkit.event.HandlerList;
import org.jspecify.annotations.NonNull;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class JobAdministrationEvent extends JobEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final JobAdminOperation operation;
    private final JobProgress previous;
    private final JobProgress current;

    public JobAdministrationEvent(UUID playerId, NamespacedKey jobId, JobAdminOperation operation, JobProgress previous,
                                  JobProgress current) {
        super(playerId, jobId);

        this.operation = Objects.requireNonNull(operation);
        this.previous = previous;
        this.current = Objects.requireNonNull(current);
    }

    public JobAdminOperation getOperation() {
        return operation;
    }

    public Optional<JobProgress> getPreviousProgress() {
        return Optional.ofNullable(previous);
    }

    public JobProgress getCurrentProgress() {
        return current;
    }

    @Override
    public @NonNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}