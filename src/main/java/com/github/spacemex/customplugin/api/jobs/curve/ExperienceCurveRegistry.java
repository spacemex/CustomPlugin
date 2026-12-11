package com.github.spacemex.customplugin.api.jobs.curve;

import com.github.spacemex.customplugin.api.jobs.ExperienceCurve;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.Map;

/**
 * All registry operations must run on the server thread
 */
public interface ExperienceCurveRegistry {

    void register(Plugin owner, NamespacedKey id, ExperienceCurveFactory factory);

    boolean unregister(Plugin owner, NamespacedKey id);

    boolean isRegistered(NamespacedKey id);

    Collection<NamespacedKey> getTypes();

    ExperienceCurve compile(NamespacedKey id, int maxLevel, Map<String, Object> parameters);
}
