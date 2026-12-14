package com.github.spacemex.customplugin.feature.items.definition;

import com.github.spacemex.customplugin.api.items.CustomItem;
import com.github.spacemex.customplugin.core.item.ItemStackDeserializer;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class YamlItemCompiler {

    private static final Set<String> ROOT_FIELDS = Set.of(
            "id",
            "enabled",
            "item"
    );

    public CustomItem compile(ConfigurationSection config) {
        validateFields(config);

        NamespacedKey id = readId(config);
        ItemStack template = ItemStackDeserializer.deserialize(config.get("item"));

        if (template.getAmount() != 1) {
            throw new IllegalArgumentException("Custom item definitions must have an amount of 1");
        }

        return new CustomItem(id, template);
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
}