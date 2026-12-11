package com.github.spacemex.customplugin.api.jobs.curve;

@FunctionalInterface
public interface ExperienceCurve {

    long getRequiredExperience(int currentLevel);
}
