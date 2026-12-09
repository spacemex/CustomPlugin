package com.github.spacemex.customplugin.api.jobs.event;

import com.github.spacemex.customplugin.api.jobs.PlayerJobProfile;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public final class JobProfileLoadedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final PlayerJobProfile profile;

    public JobProfileLoadedEvent(PlayerJobProfile profile) {
        this.profile = profile;
    }

    public PlayerJobProfile getProfile() {
        return profile;
    }

    public UUID getPlayerId() {
        return profile.playerId();
    }

    @Override
    public @NonNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
