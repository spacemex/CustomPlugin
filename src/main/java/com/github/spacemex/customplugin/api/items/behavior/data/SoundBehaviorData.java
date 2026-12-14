package com.github.spacemex.customplugin.api.items.behavior.data;

import org.bukkit.NamespacedKey;

import java.util.Objects;

public record SoundBehaviorData(NamespacedKey sound, float volume, float pitch) {

    public SoundBehaviorData {
        Objects.requireNonNull(sound);

        if (!Float.isFinite(volume) || volume < 0.0F || volume > 4.0F) {
            throw new IllegalArgumentException("Sound volume must be between 0 and 4");
        }

        if (!Float.isFinite(pitch) || pitch < 0.5F || pitch > 2.0F) {
            throw new IllegalArgumentException("Sound pitch must be between 0.5 and 2");
        }
    }
}