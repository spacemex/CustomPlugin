package com.github.spacemex.customplugin.api.jobs;

import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurve;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;

import java.util.Objects;

public record Job(NamespacedKey id, String displayName, String description, Material icon, String permission,
                  int maxLevel, ExperienceCurve experienceCurve) {

    public Job {
        Objects.requireNonNull(id);
        Objects.requireNonNull(displayName);
        Objects.requireNonNull(description);
        Objects.requireNonNull(icon);
        Objects.requireNonNull(permission);
        Objects.requireNonNull(experienceCurve);

        if (maxLevel < 1) {
            throw new IllegalArgumentException("Maximum level must be at least 1");
        }

        if (permission.isBlank()) {
            throw new IllegalArgumentException("Job permission cannot be empty");
        }
    }

    public long getRequiredExperience(int currentLevel) {
        if (currentLevel < 1 || currentLevel > maxLevel) {
            throw new IllegalArgumentException("Invalid job level: " + currentLevel);
        }

        if (currentLevel == maxLevel) {
            return 0;
        }

        long experience = experienceCurve.getRequiredExperience(currentLevel);

        if (experience <= 0) {
            throw new IllegalStateException("Experience curve returned invalid experience for job " + id);
        }

        return experience;
    }

    public boolean isMaxLevel(int level) {
        return level >= maxLevel;
    }
}
