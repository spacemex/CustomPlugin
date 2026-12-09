package com.github.spacemex.customplugin.api.jobs;

public record JobProgress(int level, long experience, boolean active) {

    public JobProgress {
        if (level < 1) {
            throw new IllegalArgumentException("Level must be at least 1");
        }

        if (experience < 0) {
            throw new IllegalArgumentException("Experience cannot be negative");
        }
    }

    public static JobProgress create() {
        return new JobProgress(1, 0L, true);
    }

    public JobProgress withActive(boolean active) {
        return new JobProgress(level, experience, active);
    }

    public JobProgress withProgress(int level, long experience) {
        return new JobProgress(level, experience, active);
    }
}
