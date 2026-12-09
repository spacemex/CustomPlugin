package com.github.spacemex.customplugin.api.jobs.reward;

@FunctionalInterface
public interface JobRewardHandler<T> {

    /**
     * Grants a reward on the server thread.
     * <p>
     * Implementations should avoid blocking operations.
     */
    void grant(JobRewardContext context, T value);
}
