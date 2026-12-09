package com.github.spacemex.customplugin.api.jobs.reward;

import java.util.List;

public record JobRewardPlan(long experience, List<JobReward<?>> rewards) {

    public JobRewardPlan {
        if (experience < 0) {
            throw new IllegalArgumentException("Experience cannot be negative");
        }

        rewards = List.copyOf(rewards);
    }

    public static JobRewardPlan none() {
        return new JobRewardPlan(0, List.of());
    }

    public static JobRewardPlan of(long experience, JobReward<?>... rewards) {
        return new JobRewardPlan(experience, List.of(rewards));
    }

    public boolean isEmpty() {
        return experience == 0 && rewards.isEmpty();
    }
}
