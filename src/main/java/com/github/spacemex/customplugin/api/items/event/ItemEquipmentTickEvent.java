package com.github.spacemex.customplugin.api.items.event;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

public final class ItemEquipmentTickEvent extends PlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    public ItemEquipmentTickEvent(Player player) {
        super(player);
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}