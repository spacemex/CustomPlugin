package com.github.spacemex.customplugin.api.jobs;

import org.bukkit.NamespacedKey;

import java.util.*;
import java.util.stream.Collectors;

public record PlayerJobProfile(UUID playerId, Map<NamespacedKey, JobProgress> jobs) {

    public PlayerJobProfile {
        Objects.requireNonNull(playerId);
        jobs = Map.copyOf(jobs);
    }

    public static PlayerJobProfile empty(UUID playerId) {
        return new PlayerJobProfile(playerId, Map.of());
    }

    public Optional<JobProgress> getProgress(NamespacedKey id) {
        return Optional.ofNullable(jobs.get(id));
    }

    public boolean hasJob(NamespacedKey id) {
        return jobs.containsKey(id);
    }

    public boolean isActive(NamespacedKey id) {
        JobProgress progress = jobs.get(id);

        return progress != null && progress.active();
    }

    public int getActiveJobCount() {
        return (int) jobs.values().stream().filter(JobProgress::active).count();
    }

    public Set<NamespacedKey> getActiveJobs() {
        return jobs.entrySet().stream().filter(entry -> entry.getValue().active())
                .map(Map.Entry::getKey).collect(Collectors.toUnmodifiableSet());
    }
}
