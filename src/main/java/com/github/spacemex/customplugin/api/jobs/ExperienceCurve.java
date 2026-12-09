package com.github.spacemex.customplugin.api.jobs;

@FunctionalInterface
public interface ExperienceCurve {

    long getRequiredExperience(int currentLevel);
}
