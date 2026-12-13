package com.github.spacemex.customplugin.api.jobs.reward;

import com.github.spacemex.customplugin.api.jobs.ExperienceGain;
import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobProgress;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

import java.util.Optional;

public record JobRewardContext(Player player, Job job, NamespacedKey actionId, JobProgress previous,
                               Optional<ExperienceGain> experienceGain, int milestoneLevel) {

    public JobRewardContext(Player player, Job job, NamespacedKey actionId, JobProgress previous, Optional<ExperienceGain> experienceGain) {
        this(player, job, actionId, previous, experienceGain, 0);
    }

    public JobProgress current() {
        return experienceGain.map(ExperienceGain::current).orElse(previous);
    }

    public int getLevelsGained() {
        return experienceGain.map(ExperienceGain::getLevelsGained).orElse(0);
    }

    public boolean hasLeveledUp() {
        return getLevelsGained() > 0;
    }

    public boolean isLevelMilestone() {
        return milestoneLevel > 0;
    }
}