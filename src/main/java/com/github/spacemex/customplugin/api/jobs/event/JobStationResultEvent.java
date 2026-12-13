package com.github.spacemex.customplugin.api.jobs.event;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public final class JobStationResultEvent extends PlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    public enum Station {
        CRAFTING,
        SMITHING,
        ANVIL,
        MERCHANT
    }

    private final Station station;
    private final ItemStack result;

    public JobStationResultEvent(Player player, Station station, ItemStack result) {
        super(player);

        this.station = Objects.requireNonNull(station);
        this.result = Objects.requireNonNull(result).clone();
    }

    public Station getStation() {
        return station;
    }

    public ItemStack getResult() {
        return result.clone();
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}