package com.github.spacemex.customplugin.feature.items.definition;

import com.github.spacemex.customplugin.api.items.CustomItem;
import com.github.spacemex.customplugin.api.items.ability.AbilityConditions;
import com.github.spacemex.customplugin.api.items.ability.ItemAbility;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehavior;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorRegistry;
import com.github.spacemex.customplugin.api.items.behavior.ItemTrigger;
import com.github.spacemex.customplugin.api.items.condition.ItemCondition;
import com.github.spacemex.customplugin.api.items.condition.ItemConditionRegistry;
import com.github.spacemex.customplugin.api.items.property.ItemProperties;
import com.github.spacemex.customplugin.api.items.property.ItemProperty;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyRegistry;
import com.github.spacemex.customplugin.core.item.ItemStackDeserializer;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.*;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class YamlItemCompiler {

    private static final Set<String> ROOT_FIELDS = Set.of(
            "id",
            "enabled",
            "item",
            "properties",
            "behaviors",
            "abilities"
    );

    private final ItemPropertyRegistry properties;
    private final ItemBehaviorRegistry behaviors;
    private final ItemConditionRegistry conditions;

    public YamlItemCompiler(ItemPropertyRegistry properties, ItemBehaviorRegistry behaviors, ItemConditionRegistry conditions) {
        this.properties = Objects.requireNonNull(properties);
        this.behaviors = Objects.requireNonNull(behaviors);
        this.conditions = Objects.requireNonNull(conditions);
    }

    public CustomItem compile(ConfigurationSection config) {
        validateFields(config);

        NamespacedKey id = readId(config);
        ItemStack template = ItemStackDeserializer.deserialize(config.get("item"));

        if (template.getAmount() != 1) {
            throw new IllegalArgumentException("Custom item definitions must have an amount of 1");
        }

        ItemProperties compiledProperties = compileProperties(config);

        return new CustomItem(id, template, compiledProperties, compileBehaviors(config), compileAbilities(config));
    }

    public static NamespacedKey readId(ConfigurationSection config) {
        Object raw = config.get("id");

        if (!(raw instanceof String value) || value.isBlank()) {
            throw new IllegalArgumentException("Missing or invalid item identifier");
        }

        String normalized = value.strip();

        if (!normalized.contains(":")) {
            normalized = PLUGIN_ID + ":" + normalized;
        }

        NamespacedKey id = NamespacedKey.fromString(normalized);

        if (id == null) {
            throw new IllegalArgumentException("Invalid item identifier: " + normalized);
        }

        if (id.toString().length() > 255) {
            throw new IllegalArgumentException("Item identifier exceeds 255 characters");
        }

        return id;
    }

    public static boolean isEnabled(ConfigurationSection config) {
        if (!config.contains("enabled")) {
            return true;
        }

        if (!config.isBoolean("enabled")) {
            throw new IllegalArgumentException("Expected a boolean for enabled");
        }

        return config.getBoolean("enabled");
    }

    private static void validateFields(ConfigurationSection config) {
        for (String key : config.getKeys(false)) {
            if (!ROOT_FIELDS.contains(key)) {
                throw new IllegalArgumentException("Unknown item property: " + key);
            }
        }
    }

    private ItemProperties compileProperties(ConfigurationSection config) {
        if (!config.contains("properties")) {
            return ItemProperties.empty();
        }

        ConfigurationSection section = config.getConfigurationSection("properties");

        if (section == null) {
            throw new IllegalArgumentException("Expected a mapping for item properties");
        }

        Map<NamespacedKey, ItemProperty<?>> compiled = new LinkedHashMap<>();

        for (var entry : section.getValues(false).entrySet()) {
            try {
                String name = entry.getKey();

                if (!name.contains(":")) {
                    name = PLUGIN_ID + ":" + name;
                }

                NamespacedKey id = NamespacedKey.fromString(name);

                if (id == null) {
                    throw new IllegalArgumentException("Invalid property identifier: " + name);
                }

                if (compiled.containsKey(id)) {
                    throw new IllegalArgumentException("Duplicate item property: " + id);
                }

                ItemProperty<?> property = properties.deserialize(id, entry.getValue());

                compiled.put(id, property);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid property " + entry.getKey() + ": " + e.getMessage(), e);
            }
        }

        return new ItemProperties(compiled);
    }

    private List<ItemBehavior<?>> compileBehaviors(ConfigurationSection config) {
        if (!config.contains("behaviors")) {
            return List.of();
        }

        return compileBehaviorList(config.get("behaviors"), null, 32);
    }

    private List<ItemBehavior<?>> compileBehaviorList(Object raw, ItemTrigger inheritedTrigger, int maximum) {
        if (!(raw instanceof List<?> entries)) {
            throw new IllegalArgumentException("Expected a list of item behaviors");
        }

        if (entries.size() > maximum) {
            throw new IllegalArgumentException("Too many item behaviors");
        }

        List<ItemBehavior<?>> compiled = new ArrayList<>();

        for (int i = 0; i < entries.size(); i++) {
            try {
                Map<?, ?> entry = requireMap(entries.get(i), "behavior");
                String typeName = requireText(entry.get("type"), "type");

                if (!typeName.contains(":")) {
                    typeName = PLUGIN_ID + ":" + typeName;
                }

                NamespacedKey typeId = NamespacedKey.fromString(typeName);

                if (typeId == null) {
                    throw new IllegalArgumentException("Invalid behavior identifier: " + typeName);
                }

                ItemTrigger trigger = inheritedTrigger;

                if (inheritedTrigger == null) {
                    trigger = parseTrigger(entry.get("trigger"));
                } else if (entry.containsKey("trigger")) {
                    throw new IllegalArgumentException("Grouped behaviors inherit their ability's trigger");
                }

                Map<String, Object> parameters = new LinkedHashMap<>();

                for (var field : entry.entrySet()) {
                    if (!(field.getKey() instanceof String key)) {
                        throw new IllegalArgumentException("Expected a behavior parameter name");
                    }

                    if (key.equals("type") || key.equals("trigger")) {
                        continue;
                    }

                    parameters.put(key, field.getValue());
                }

                compiled.add(behaviors.deserialize(typeId, trigger, parameters));

            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid behaviors[" + i + "]: " + e.getMessage(), e);
            }
        }

        return List.copyOf(compiled);
    }

    private List<ItemAbility> compileAbilities(ConfigurationSection config) {
        if (!config.contains("abilities")) {
            return List.of();
        }

        Object raw = config.get("abilities");

        if (!(raw instanceof List<?> entries)) {
            throw new IllegalArgumentException("Expected a list of item abilities");
        }

        if (entries.size() > 32) {
            throw new IllegalArgumentException("An item cannot contain more than 32 abilities");
        }

        List<ItemAbility> compiled = new ArrayList<>();

        for (int i = 0; i < entries.size(); i++) {
            try {
                Map<?, ?> entry = requireMap(entries.get(i), "ability");

                validateMapFields(entry, Set.of("id", "trigger", "cooldown", "consume-item", "conditions", "behaviors"));

                String id = requireText(entry.get("id"), "id");
                ItemTrigger trigger = parseTrigger(entry.get("trigger"));

                int cooldown = entry.containsKey("cooldown") ? requireInteger(entry.get("cooldown")) : 0;
                int consumeItem = entry.containsKey("consume-item") ? requireInteger(entry.get("consume-item")) : 0;

                AbilityConditions conditions = entry.containsKey("conditions") ? compileAbilityConditions(entry.get("conditions")) : AbilityConditions.empty();

                List<ItemBehavior<?>> effects = compileBehaviorList(entry.get("behaviors"), trigger, 16);

                compiled.add(new ItemAbility(id, trigger, cooldown, consumeItem, conditions, effects));

            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid abilities[" + i + "]: " + e.getMessage(), e);
            }
        }

        return List.copyOf(compiled);
    }

    private AbilityConditions compileAbilityConditions(Object raw) {
        Map<?, ?> entries = requireMap(raw, "ability conditions");

        if (entries.size() > 32) {
            throw new IllegalArgumentException("Too many ability conditions");
        }

        List<ItemCondition<?>> compiled = new ArrayList<>();
        Set<NamespacedKey> seen = new HashSet<>();

        for (var entry : entries.entrySet()) {
            try {
                String name = requireText(entry.getKey(), "condition identifier");

                if (!name.contains(":")) {
                    name = PLUGIN_ID + ":" + name;
                }

                NamespacedKey id = NamespacedKey.fromString(name);

                if (id == null) {
                    throw new IllegalArgumentException("Invalid condition identifier: " + name);
                }

                if (!seen.add(id)) {
                    throw new IllegalArgumentException("Duplicate ability condition: " + id);
                }

                compiled.add(conditions.deserialize(id, entry.getValue()));

            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid ability condition " + entry.getKey() + ": " + e.getMessage(), e);
            }
        }

        return new AbilityConditions(compiled);
    }

    private static Map<?, ?> requireMap(Object value, String field) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Expected a mapping for " + field);
        }

        return map;
    }

    private static String requireText(Object value, String field) {
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("Expected a non-empty string for " + field);
        }

        return text.strip();
    }

    private static ItemTrigger parseTrigger(Object value) {
        return ItemTrigger.valueOf(requireText(value, "trigger").toUpperCase(Locale.ROOT));
    }

    private static BigDecimal requireDecimal(Object value) {
        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Expected a numeric value: " + value);
        }

        return new BigDecimal(value.toString());
    }

    private static int requireInteger(Object value) {
        return requireDecimal(value).intValueExact();
    }

    private static void validateMapFields(Map<?, ?> map, Set<String> allowed) {
        for (Object key : map.keySet()) {
            if (!(key instanceof String field) || !allowed.contains(field)) {
                throw new IllegalArgumentException("Unknown configuration field: " + key);
            }
        }
    }
}