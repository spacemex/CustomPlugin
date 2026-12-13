package com.github.spacemex.customplugin.api.jobs.event;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

import java.util.Objects;

public final class JobBiomeVisitEvent extends PlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final NamespacedKey previousBiome;
    private final NamespacedKey biome;
    private final boolean firstDiscovery;

    public JobBiomeVisitEvent(Player player, NamespacedKey previousBiome, NamespacedKey biome, boolean firstDiscovery) {
        super(player);

        this.previousBiome = previousBiome;
        this.biome = Objects.requireNonNull(biome);
        this.firstDiscovery = firstDiscovery;
    }

    public NamespacedKey getPreviousBiome() {
        return previousBiome;
    }

    public NamespacedKey getBiome() {
        return biome;
    }

    public boolean isFirstDiscovery() {
        return firstDiscovery;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}