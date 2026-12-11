package com.github.spacemex.customplugin.feature.jobs.curve;

import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurve;
import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurveFactory;
import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurveRegistry;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.*;

public final class DefaultExperienceCurveRegistry implements ExperienceCurveRegistry {

    private static final int MAX_SUPPORTED_LEVEL = 10_000;
    private final Map<NamespacedKey, RegisteredCurve> curves = new LinkedHashMap<>();

    @Override
    public void register(Plugin owner, NamespacedKey id, ExperienceCurveFactory factory) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(id);
        Objects.requireNonNull(factory);

        if (curves.containsKey(id)) {
            throw new IllegalArgumentException("Experience curve already registered: " + id);
        }

        curves.put(id, new RegisteredCurve(owner, factory));
    }

    @Override
    public boolean unregister(Plugin owner, NamespacedKey id) {
        requireMainThread();

        RegisteredCurve registered = curves.get(id);

        if (registered == null || registered.owner() != owner) {
            return false;
        }

        curves.remove(id);
        return true;
    }

    @Override
    public boolean isRegistered(NamespacedKey id) {
        return curves.containsKey(id);
    }

    @Override
    public Collection<NamespacedKey> getTypes() {
        return List.copyOf(curves.keySet());
    }

    @Override
    public ExperienceCurve compile(NamespacedKey id, int maxLevel, Map<String, Object> parameters) {
        requireMainThread();

        Objects.requireNonNull(id);
        Objects.requireNonNull(parameters);

        if (maxLevel < 1 || maxLevel > MAX_SUPPORTED_LEVEL) {
            throw new IllegalArgumentException("Invalid maximum level: " + maxLevel);
        }

        RegisteredCurve registered = curves.get(id);

        if (registered == null) {
            throw new IllegalArgumentException("Unknown experience curve: " + id);
        }

        if (!registered.owner().isEnabled()) {
            throw new IllegalStateException("Experience curve provider is disabled: " + id);
        }

        ExperienceCurve source = Objects.requireNonNull(registered.factory().create(maxLevel, Map.copyOf(parameters)), "Experience curve factory returned null");

        long[] requirements = new long[maxLevel + 1];

        for (int level = 1; level < maxLevel; level++) {
            long required;

            try {
                required = source.getRequiredExperience(level);

            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid experience curve " + id + " at level " + level, e);
            }

            if (required <= 0) {
                throw new IllegalArgumentException("Experience requirement must be positive" + " for curve " + id + " at level " + level);
            }

            requirements[level] = required;
        }

        requirements[maxLevel] = 0L;
        return level -> {
            if (level < 1 || level > maxLevel) {
                throw new IllegalArgumentException("Invalid experience curve level: " + level);
            }

            return requirements[level];
        };
    }

    public void unregisterAll(Plugin owner) {
        requireMainThread();
        curves.values().removeIf(registered -> registered.owner() == owner);
    }

    public void shutdown() {
        curves.clear();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Experience curves must be managed" + " on the server thread");
        }
    }

    private record RegisteredCurve(Plugin owner, ExperienceCurveFactory factory) {
    }
}