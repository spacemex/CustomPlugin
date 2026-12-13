package com.github.spacemex.customplugin.api.jobs;

import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurve;
import com.github.spacemex.customplugin.api.jobs.reward.JobReward;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public record Job(NamespacedKey id, String displayName, String description, ItemStack iconStack, String permission,
                  int maxLevel, ExperienceCurve experienceCurve, Map<Integer, List<JobReward<?>>> levelRewards) {

    public Job {
        Objects.requireNonNull(id);
        Objects.requireNonNull(displayName);
        Objects.requireNonNull(description);
        Objects.requireNonNull(iconStack);
        Objects.requireNonNull(permission);
        Objects.requireNonNull(experienceCurve);

        if (maxLevel < 1) {
            throw new IllegalArgumentException("Maximum level must be at least 1");
        }

        if (permission.isBlank()) {
            throw new IllegalArgumentException("Job permission cannot be empty");
        }

        if (iconStack.getType().isAir() || !iconStack.getType().isItem()) {
            throw new IllegalArgumentException("Invalid job icon");
        }

        iconStack = iconStack.clone();
        iconStack.setAmount(1);

        Objects.requireNonNull(levelRewards);

        Map<Integer, List<JobReward<?>>> sorted = new TreeMap<>();

        for (var entry : levelRewards.entrySet()) {
            int level = Objects.requireNonNull(entry.getKey());

            if (level < 2 || level > maxLevel) {
                throw new IllegalArgumentException("Invalid reward milestone level: " + level);
            }

            List<JobReward<?>> rewards = List.copyOf(entry.getValue());

            if (rewards.isEmpty()) {
                throw new IllegalArgumentException("Milestone rewards cannot be empty: " + level);
            }

            sorted.put(level, rewards);
        }

        levelRewards = Collections.unmodifiableMap(sorted);
    }

    public Job(NamespacedKey id, String displayName, String description, Material icon, String permission, int maxLevel,
               ExperienceCurve experienceCurve) {
        this(id, displayName, description, new ItemStack(icon), permission, maxLevel, experienceCurve, Map.of());
    }

    public Job(NamespacedKey id, String displayName, String description, ItemStack iconStack, String permission, int maxLevel,
               ExperienceCurve experienceCurve) {
        this(id, displayName, description, iconStack, permission, maxLevel, experienceCurve, Map.of());
    }

    public Job(NamespacedKey id, String displayName, String description, Material icon, String permission, int maxLevel,
               ExperienceCurve experienceCurve, Map<Integer, List<JobReward<?>>> levelRewards) {
        this(id, displayName, description, new ItemStack(icon), permission, maxLevel, experienceCurve, levelRewards);
    }

    public Material icon() {
        return iconStack.getType();
    }

    @Override
    public ItemStack iconStack() {
        return iconStack.clone();
    }

    public long getRequiredExperience(int currentLevel) {
        if (currentLevel < 1 || currentLevel > maxLevel) {
            throw new IllegalArgumentException("Invalid job level: " + currentLevel);
        }

        if (currentLevel == maxLevel) {
            return 0;
        }

        long experience = experienceCurve.getRequiredExperience(currentLevel);

        if (experience <= 0) {
            throw new IllegalStateException("Experience curve returned invalid experience for job " + id);
        }

        return experience;
    }

    public boolean isMaxLevel(int level) {
        return level >= maxLevel;
    }
}
