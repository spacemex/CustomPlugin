package com.github.spacemex.customplugin.api.jobs.condition;

import com.github.spacemex.customplugin.api.jobs.JobProgress;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

import java.util.Objects;

public record JobConditionContext(Player player, NamespacedKey jobId, NamespacedKey actionId, JobProgress progress) {

    public JobConditionContext {
        Objects.requireNonNull(player);
        Objects.requireNonNull(jobId);
        Objects.requireNonNull(actionId);
        Objects.requireNonNull(progress);
    }
}
