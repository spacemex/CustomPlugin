package com.github.spacemex.customplugin.api.items.event;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

import java.util.Objects;

public final class CustomItemTriggerEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final ItemBehaviorContext context;
    private boolean cancelled;

    public CustomItemTriggerEvent(ItemBehaviorContext context) {
        super(Objects.requireNonNull(context).player());

        this.context = context;
    }

    public ItemBehaviorContext getContext() {
        return context;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}