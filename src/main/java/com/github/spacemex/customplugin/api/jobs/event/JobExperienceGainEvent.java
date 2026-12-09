package com.github.spacemex.customplugin.api.jobs.event;

import com.github.spacemex.customplugin.api.jobs.ExperienceGain;
import org.bukkit.NamespacedKey;
import org.bukkit.event.HandlerList;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

public final class JobExperienceGainEvent extends JobEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final ExperienceGain gain;
    private final NamespacedKey actionId;

    public JobExperienceGainEvent(ExperienceGain gain, NamespacedKey actionId) {
        super(gain.playerId(), gain.jobId());

        this.gain = gain;
        this.actionId = actionId;
    }

    public ExperienceGain getGain() {
        return gain;
    }

    public long getExperience() {
        return gain.awardedExperience();
    }

    public Optional<NamespacedKey> getActionId() {
        return Optional.ofNullable(actionId);
    }

    public boolean isActionReward() {
        return actionId != null;
    }

    @Override
    public @NonNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
