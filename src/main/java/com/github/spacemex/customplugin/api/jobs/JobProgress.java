package com.github.spacemex.customplugin.api.jobs;

public record JobProgress(int level, long experience, boolean active, int highestLevel) {

    public JobProgress {
        if (level < 1) {
            throw new IllegalArgumentException("Level must be at least 1");
        }

        if (experience < 0) {
            throw new IllegalArgumentException("Experience cannot be negative");
        }

        if (highestLevel < level) {
            throw new IllegalArgumentException("Highest level cannot be below current level");
        }
    }

    public JobProgress(int level, long experience, boolean active) {
        this(level, experience, active, level);
    }

    public static JobProgress create() {
        return new JobProgress(1, 0L, true, 1);
    }

    public JobProgress withActive(boolean active) {
        return new JobProgress(level, experience, active, highestLevel);
    }

    public JobProgress withProgress(int level, long experience) {
        return new JobProgress(level, experience, active, Math.max(highestLevel, level));
    }
}