package com.github.spacemex.customplugin.feature.jobs.definition;

import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActionType;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardRule;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;

import java.util.Objects;

public record CompiledJobAction<E extends Event>(NamespacedKey jobId, JobActionType<E> action, JobRewardRule<E> rule) {

    public CompiledJobAction {
        Objects.requireNonNull(jobId);
        Objects.requireNonNull(action);
        Objects.requireNonNull(rule);
    }

    public void register(Plugin owner, JobsService jobs) {
        jobs.actions().registerRewardRule(owner, jobId, action, rule);
    }
}