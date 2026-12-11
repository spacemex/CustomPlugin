package com.github.spacemex.customplugin.api.jobs.curve;

import java.util.Map;

@FunctionalInterface
public interface ExperienceCurveFactory {

    /**
     * Creates an experience curve using validated configuration.
     * <p>
     * The returned curve must provide a positive XP requirement
     * for every level below maxLevel
     */
    ExperienceCurve create(int maxLevel, Map<String, Object> parameters);
}
