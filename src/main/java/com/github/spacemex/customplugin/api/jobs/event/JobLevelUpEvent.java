package com.github.spacemex.customplugin.api.jobs.event;

import com.github.spacemex.customplugin.api.jobs.ExperienceGain;
import org.bukkit.event.HandlerList;
import org.jspecify.annotations.NonNull;

public final class JobLevelUpEvent extends JobEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final ExperienceGain gain;

    public JobLevelUpEvent(ExperienceGain gain) {
        super(gain.playerId(), gain.jobId());

        this.gain = gain;
    }

    public ExperienceGain getGain() {
        return gain;
    }

    public int getPreviousLevel() {
        return gain.previous().level();
    }

    public int getNewLevel() {
        return gain.current().level();
    }

    @Override
    public @NonNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
