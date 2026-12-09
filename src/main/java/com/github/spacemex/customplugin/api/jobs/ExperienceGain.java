package com.github.spacemex.customplugin.api.jobs;

import org.bukkit.NamespacedKey;

import java.util.UUID;

public record ExperienceGain(UUID playerId, NamespacedKey jobId, JobProgress previous, JobProgress current,
                             long awardedExperience) {

    public int getLevelsGained() {
        return current.level() - previous.level();
    }

    public boolean hasLeveledUp() {
        return getLevelsGained() > 0;
    }
}
