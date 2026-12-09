package com.github.spacemex.customplugin.api.jobs.action;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;

@FunctionalInterface
public interface JobActionRule<E extends Event> {

    long getExperience(Player player, E event);
}
