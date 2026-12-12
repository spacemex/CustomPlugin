package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobProgress;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdminOperation;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdminResult;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdminResult.Status;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdministrationService;
import com.github.spacemex.customplugin.api.jobs.event.JobAdministrationEvent;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;

import java.util.Objects;
import java.util.UUID;

final class DefaultJobAdministrationService implements JobAdministrationService {

    private final DefaultJobsService jobs;
    private final JobProfileStore profiles;

    DefaultJobAdministrationService(DefaultJobsService jobs, JobProfileStore profiles) {
        this.jobs = Objects.requireNonNull(jobs);
        this.profiles = Objects.requireNonNull(profiles);
    }

    @Override
    public JobAdminResult apply(UUID playerId, NamespacedKey jobId, JobAdminOperation operation, long value) {
        requireMainThread();

        Objects.requireNonNull(playerId);
        Objects.requireNonNull(jobId);
        Objects.requireNonNull(operation);

        if (!isValidValue(operation, value)) {
            return JobAdminResult.failure(Status.INVALID_VALUE);
        }

        Job job = jobs.getJob(jobId).orElse(null);

        boolean requiresJob = operation != JobAdminOperation.FORCE_LEAVE && operation != JobAdminOperation.RESET;

        if (requiresJob && job == null) {
            return JobAdminResult.failure(Status.JOB_NOT_FOUND);
        }

        if (!jobs.isProfileLoaded(playerId)) {
            jobs.requestProfileLoad(playerId);
            return JobAdminResult.failure(Status.PROFILE_LOADING);
        }

        JobProgress previous = jobs.getProfile(playerId).getProgress(jobId).orElse(null);

        if (previous == null && operation != JobAdminOperation.FORCE_JOIN) {
            return JobAdminResult.failure(Status.PROGRESSION_NOT_FOUND);
        }

        JobProgress updated;

        switch (operation) {
            case FORCE_JOIN -> {
                updated = previous == null ? JobProgress.create() : previous.withActive(true);
            }
            case FORCE_LEAVE -> {
                updated = previous.withActive(false);
            }
            case RESET -> {
                updated = previous.withProgress(1, 0L);
            }
            case ADD_XP -> {
                if (job.isMaxLevel(previous.level())) {
                    return JobAdminResult.failure(Status.MAX_LEVEL_REACHED);
                }

                updated = JobProgression.award(playerId, job, previous, value).current();
            }
            case REMOVE_XP -> {
                long experience = previous.experience() - Math.min(previous.experience(), value);
                updated = previous.withProgress(previous.level(), experience);
            }
            case SET_XP -> {
                if (job.isMaxLevel(previous.level())) {
                    if (value != 0L) {
                        return JobAdminResult.failure(Status.MAX_LEVEL_REACHED);
                    }
                } else {
                    long required = job.getRequiredExperience(previous.level());

                    if (value >= required) {
                        return JobAdminResult.failure(Status.INVALID_VALUE);
                    }
                }

                updated = previous.withProgress(previous.level(), value);
            }

            case SET_LEVEL -> {
                if (value > job.maxLevel()) {
                    return JobAdminResult.failure(Status.INVALID_VALUE);
                }

                updated = previous.withProgress((int) value, 0L);
            }

            default -> throw new IllegalStateException("Unsupported administration operation: " + operation);
        }

        if (Objects.equals(previous, updated)) {
            return new JobAdminResult(Status.NO_CHANGE, previous, updated);
        }

        profiles.put(playerId, jobId, updated);

        Bukkit.getPluginManager().callEvent(new JobAdministrationEvent(playerId, jobId, operation, previous, updated));

        return new JobAdminResult(Status.SUCCESS, previous, updated);
    }

    @Override
    public void requestSave() {
        requireMainThread();
        jobs.saveProfiles();
    }

    private boolean isValidValue(JobAdminOperation operation, long value) {
        return switch (operation) {
            case ADD_XP, REMOVE_XP, SET_LEVEL -> value > 0;
            case SET_XP -> value >= 0;
            case FORCE_JOIN, FORCE_LEAVE, RESET -> value == 0;
        };
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Job administration must run on the server thread");
        }
    }
}