package com.github.spacemex.customplugin.api.items.behavior.data;

import org.bukkit.Particle;

import java.util.Objects;

public record ParticleBehaviorData(Particle particle, int count) {

    public ParticleBehaviorData {
        Objects.requireNonNull(particle);

        if (count < 1 || count > 100) {
            throw new IllegalArgumentException("Particle count must be between 1 and 100");
        }

        if (particle.getDataType() != Void.class) {
            throw new IllegalArgumentException("Particles requiring additional data " + "are not supported yet");
        }
    }
}