package com.github.spacemex.customplugin.api.jobs.reward;

import java.util.Objects;

public record JobReward<T>(JobRewardType<T> type, T value) {

    public JobReward {
        Objects.requireNonNull(type);
        Objects.requireNonNull(value);

        if (!type.valueType().isInstance(value)) {
            throw new IllegalArgumentException("Invalid value for reward type: " + type.id());
        }
    }

    public static <T> JobReward<T> of(JobRewardType<T> type, T value) {
        return new JobReward<>(type, value);
    }
}
