package com.github.spacemex.customplugin.api.jobs.reward;

import org.bukkit.NamespacedKey;

import java.util.Objects;

public record JobRewardType<T>(NamespacedKey id, Class<T> valueType) {

    public JobRewardType {
        Objects.requireNonNull(id);
        Objects.requireNonNull(valueType);
    }
}
