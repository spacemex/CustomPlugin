package com.github.spacemex.customplugin.api.items.behavior.data;

public record FeedBehaviorData(int food, float saturation) {

    public FeedBehaviorData {
        if (food < 1 || food > 20) {
            throw new IllegalArgumentException("Food amount must be between 1 and 20");
        }

        if (!Float.isFinite(saturation) || saturation < 0.0F || saturation > 20.0F) {
            throw new IllegalArgumentException("Saturation must be between 0 and 20");
        }
    }
}