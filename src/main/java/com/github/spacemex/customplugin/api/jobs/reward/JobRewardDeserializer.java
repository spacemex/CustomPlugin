package com.github.spacemex.customplugin.api.jobs.reward;

@FunctionalInterface
public interface JobRewardDeserializer<T> {

    /**
     * Converts a configuration value into a typed reward value.
     * <p>
     * Implementations should validate the supplied value
     * and return an immutable or safely reusable object.
     * <p>
     * Invalid values should throw IllegalArgumentException.
     */
    T deserialize(Object value);
}