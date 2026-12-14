package com.github.spacemex.customplugin.feature.items.definition;

import com.github.spacemex.customplugin.api.items.CustomItem;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehavior;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorRegistry;
import com.github.spacemex.customplugin.api.items.behavior.ItemTrigger;
import com.github.spacemex.customplugin.api.items.property.ItemProperties;
import com.github.spacemex.customplugin.api.items.property.ItemProperty;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyRegistry;
import com.github.spacemex.customplugin.core.item.ItemStackDeserializer;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.*;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class YamlItemCompiler {

    private static final Set<String> ROOT_FIELDS = Set.of(
            "id",
            "enabled",
            "item",
            "properties",
            "behaviors"
    );

    private final ItemPropertyRegistry properties;
    private final ItemBehaviorRegistry behaviors;

    public YamlItemCompiler(ItemPropertyRegistry properties, ItemBehaviorRegistry behaviors) {
        this.properties = Objects.requireNonNull(properties);
        this.behaviors = Objects.requireNonNull(behaviors);
    }

    public CustomItem compile(ConfigurationSection config) {
        validateFields(config);

        NamespacedKey id = readId(config);
        ItemStack template = ItemStackDeserializer.deserialize(config.get("item"));

        if (template.getAmount() != 1) {
            throw new IllegalArgumentException("Custom item definitions must have an amount of 1");
        }

        ItemProperties compiledProperties = compileProperties(config);

        return new CustomItem(id, template, compiledProperties, compileBehaviors(config));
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

        Object raw = config.get("behaviors");

        if (!(raw instanceof List<?> entries)) {
            throw new IllegalArgumentException("Expected a list of item behaviors");
        }

        if (entries.size() > 32) {
            throw new IllegalArgumentException("An item cannot contain more than 32 behaviors");
        }

        List<ItemBehavior<?>> compiled = new ArrayList<>();

        for (int i = 0; i < entries.size(); i++) {
            try {
                if (!(entries.get(i) instanceof Map<?, ?> entry)) {
                    throw new IllegalArgumentException("Expected a behavior mapping");
                }

                if (!(entry.get("type") instanceof String typeName) || typeName.isBlank()) {
                    throw new IllegalArgumentException("Missing behavior type");
                }

                String normalized = typeName.strip();

                if (!normalized.contains(":")) {
                    normalized = PLUGIN_ID + ":" + normalized;
                }

                NamespacedKey typeId = NamespacedKey.fromString(normalized);

                if (typeId == null) {
                    throw new IllegalArgumentException("Invalid behavior identifier: " + normalized);
                }

                if (!(entry.get("trigger") instanceof String triggerName) || triggerName.isBlank()) {
                    throw new IllegalArgumentException("Missing behavior trigger");
                }

                ItemTrigger trigger = ItemTrigger.valueOf(triggerName.strip().toUpperCase(Locale.ROOT));

                Map<String, Object> parameters = new LinkedHashMap<>();

                for (var field : entry.entrySet()) {
                    if (!(field.getKey() instanceof String key)) {
                        throw new IllegalArgumentException("Expected a behavior property name");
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
}