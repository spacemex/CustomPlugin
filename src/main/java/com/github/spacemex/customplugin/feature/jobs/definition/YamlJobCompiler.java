package com.github.spacemex.customplugin.feature.jobs.definition;

import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurve;
import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.permissions.PermissionDefault;

import java.math.BigDecimal;
import java.util.*;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class YamlJobCompiler {

    private static final int MAX_SUPPORTED_LEVEL = 10_000;

    private static final Set<String> ROOT_FIELDS = Set.of(
            "id",
            "enabled",
            "display-name",
            "description",
            "icon",
            "permission",
            "permission-default",
            "progression",
            "actions"
    );

    private final JobsService jobs;
    private final JobActionCompiler actionCompiler;

    public YamlJobCompiler(JobsService jobs) {
        this.jobs = Objects.requireNonNull(jobs);
        this.actionCompiler = new JobActionCompiler(jobs);
    }

    public CompiledJobDefinition compile(ConfigurationSection config) {
        validateFields(config, ROOT_FIELDS);

        NamespacedKey id = readId(config);
        String displayName = requireString(config, "display-name");
        String description = requireString(config, "description");
        Material icon = parseIcon(requireString(config, "icon"));
        String permission = requireString(config, "permission");

        if (!permission.matches("[a-z0-9_.-]+")) {
            throw new IllegalArgumentException("Invalid permission node: " + permission);
        }

        PermissionDefault permissionDefault = readBoolean(config, "permission-default", false) ?
                PermissionDefault.TRUE : PermissionDefault.FALSE;

        ConfigurationSection progression = requireSection(config, "progression");

        validateFields(progression, Set.of("max-level", "experience-curve"));

        int maxLevel = Math.toIntExact(requirePositiveLong(progression, "max-level"));

        if (maxLevel > MAX_SUPPORTED_LEVEL) {
            throw new IllegalArgumentException("Maximum level cannot exceed " + MAX_SUPPORTED_LEVEL);
        }

        ExperienceCurve curve = compileCurve(progression, maxLevel);
        Job job = new Job(id, displayName, description, icon, permission, maxLevel, curve);
        var actions = actionCompiler.compile(id, config.get("actions"));

        return new CompiledJobDefinition(job, permissionDefault, actions);
    }

    public static NamespacedKey readId(ConfigurationSection config) {
        String value = requireString(config, "id");

        if (!value.contains(":")) {
            value = "customplugin:" + value;
        }

        NamespacedKey id = NamespacedKey.fromString(value);

        if (id == null) {
            throw new IllegalArgumentException("Invalid job identifier: " + value);
        }

        if (id.toString().length() > 255) {
            throw new IllegalArgumentException("Job identifier exceeds 255 characters");
        }

        return id;
    }

    public static boolean isEnabled(ConfigurationSection config) {
        return readBoolean(config, "enabled", true);
    }

    private ExperienceCurve compileCurve(ConfigurationSection progression, int maxLevel) {
        ConfigurationSection section = requireSection(progression, "experience-curve");

        String type = requireString(section, "type");

        if (!type.contains(":")) {
            type = PLUGIN_ID + ":" + type.toLowerCase(Locale.ROOT);
        }

        NamespacedKey id = NamespacedKey.fromString(type);

        if (id == null) {
            throw new IllegalArgumentException("Invalid experience curve identifier: " + type);
        }

        Map<String, Object> parameters = new LinkedHashMap<>(section.getValues(false));

        parameters.remove("type");

        return jobs.curves().compile(id, maxLevel, parameters);
    }

    private static Material parseIcon(String value) {
        Material material = Material.matchMaterial(value);

        if (material == null || material.isAir() || !material.isItem()) {
            throw new IllegalArgumentException("Invalid job icon: " + value);
        }

        return material;
    }

    private static long requirePositiveLong(ConfigurationSection config, String path) {
        Object value = config.get(path);

        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Expected a whole number: " + path);
        }

        long result;

        try {
            result = new BigDecimal(value.toString()).longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Invalid number for " + path + ": " + value, e);
        }

        if (result <= 0) {
            throw new IllegalArgumentException(path + " must be greater than zero");
        }

        return result;
    }

    private static boolean readBoolean(ConfigurationSection config, String path, boolean fallback) {
        if (!config.contains(path)) {
            return fallback;
        }

        if (!config.isBoolean(path)) {
            throw new IllegalArgumentException("Expected a boolean: " + path);
        }

        return config.getBoolean(path);
    }

    private static String requireString(ConfigurationSection config, String path) {
        Object value = config.get(path);
        if (!(value instanceof String string) || string.isBlank()) {
            throw new IllegalArgumentException("Missing or invalid string: " + path);
        }

        return string.trim();
    }

    private static ConfigurationSection requireSection(ConfigurationSection config, String path) {
        ConfigurationSection section = config.getConfigurationSection(path);

        if (section == null) {
            throw new IllegalArgumentException("Missing configuration section: " + path);
        }

        return section;
    }

    private static void validateFields(ConfigurationSection config, Set<String> allowed) {
        for (String key : config.getKeys(false)) {
            if (!allowed.contains(key)) {
                throw new IllegalArgumentException("Unknown property: " + key);
            }
        }
    }
}