package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.ExperienceGain;
import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobProgress;

import java.util.UUID;

final class JobProgression {

    private JobProgression() {
    }

    static ExperienceGain award(UUID playerId, Job job, JobProgress progress, long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Experience amount must be positive");
        }

        int level = progress.level();
        long experience = progress.experience();
        long remaining = amount;

        while (remaining > 0 && !job.isMaxLevel(level)) {
            long required = job.getRequiredExperience(level);

            if (experience >= required) {
                throw new IllegalStateException("Invalid stored experience for job " + job.id());
            }

            long needed = required - experience;

            if (remaining < needed) {
                experience += remaining;
                remaining = 0;
            } else {
                remaining -= needed;
                experience = 0;
                level++;
            }
        }

        if (job.isMaxLevel(level)) {
            experience = 0;
        }

        JobProgress updated = progress.withProgress(level, experience);

        return new ExperienceGain(playerId, job.id(), progress, updated, amount - remaining);
    }

    static JobProgress normalize(Job job, JobProgress progress) {
        int level = progress.level();
        long experience = progress.experience();

        if (job.isMaxLevel(level)) {
            return progress;
        }

        while (experience > 0 && !job.isMaxLevel(level)) {
            long required = job.getRequiredExperience(level);

            if (experience < required) {
                break;
            }

            experience -= required;
            level++;
        }

        if (level == progress.level() && experience == progress.experience()) {
            return progress;
        }

        return progress.withProgress(level, experience);
    }
}
