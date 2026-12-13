package com.github.spacemex.customplugin.feature.jobs.definition;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurve;
import com.github.spacemex.customplugin.api.jobs.reward.JobReward;
import com.github.spacemex.customplugin.core.item.ItemStackDeserializer;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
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
            "actions",
            "level-rewards"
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
        ItemStack icon = ItemStackDeserializer.deserialize(config.get("icon"));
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
        var levelRewards = compileLevelRewards(config, maxLevel);
        Job job = new Job(id, displayName, description, icon, permission, maxLevel, curve, levelRewards);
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

    private Map<Integer, List<JobReward<?>>> compileLevelRewards(ConfigurationSection config, int maxLevel) {
        if (!config.contains("level-rewards")) {
            return Map.of();
        }

        ConfigurationSection section = requireSection(config, "level-rewards");
        Map<Integer, List<JobReward<?>>> milestones = new TreeMap<>();

        for (String levelKey : section.getKeys(false)) {
            try {
                int level = Integer.parseInt(levelKey);

                if (level < 2 || level > maxLevel) {
                    throw new IllegalArgumentException("Milestone level is outside the job's level range");
                }

                if (milestones.containsKey(level)) {
                    throw new IllegalArgumentException("Duplicate milestone level: " + level);
                }

                ConfigurationSection rewardSection = requireSection(section, levelKey);

                List<JobReward<?>> rewards = new ArrayList<>();
                Set<NamespacedKey> seen = new HashSet<>();

                for (var entry : rewardSection.getValues(false).entrySet()) {

                    String type = entry.getKey();

                    if (!type.contains(":")) {
                        type = PLUGIN_ID + ":" + type;
                    }

                    NamespacedKey rewardId = NamespacedKey.fromString(type);

                    if (rewardId == null) {
                        throw new IllegalArgumentException("Invalid reward type: " + type);
                    }

                    if (!seen.add(rewardId)) {
                        throw new IllegalArgumentException("Duplicate reward type: " + rewardId);
                    }

                    rewards.add(jobs.rewards().deserialize(rewardId, entry.getValue()));
                }

                if (rewards.isEmpty()) {
                    throw new IllegalArgumentException("Milestone reward cannot be empty");
                }

                milestones.put(level, List.copyOf(rewards));

            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid level reward at level " + levelKey + ": " + e.getMessage(), e);
            }
        }

        return milestones;
    }
}