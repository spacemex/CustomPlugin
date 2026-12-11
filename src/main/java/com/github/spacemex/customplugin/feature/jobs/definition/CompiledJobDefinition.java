package com.github.spacemex.customplugin.feature.jobs.definition;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Objects;

public record CompiledJobDefinition(Job job, PermissionDefault permissionDefault, List<CompiledJobAction<?>> actions) {

    public CompiledJobDefinition {
        Objects.requireNonNull(job);
        Objects.requireNonNull(permissionDefault);

        actions = List.copyOf(actions);

        for (var action : actions) {
            if (!action.jobId().equals(job.id())) {
                throw new IllegalArgumentException("Action belongs to a different job");
            }
        }
    }

    public void register(Plugin owner, JobsService jobs) {
        jobs.registerJob(owner, job);

        try {
            for (var action : actions) {
                action.register(owner, jobs);
            }
        } catch (RuntimeException e) {
            jobs.unregisterJob(owner, job.id());
            throw e;
        }
    }
}