package com.github.spacemex.customplugin.api.jobs.reward;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;

@FunctionalInterface
public interface JobRewardRule<E extends Event> {

    JobRewardPlan getRewards(Player player, E event);
}
