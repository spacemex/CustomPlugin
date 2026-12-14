package com.github.spacemex.customplugin.feature.items.property;

import com.github.spacemex.customplugin.api.items.property.ItemPropertyRegistry;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyTypes;
import org.bukkit.plugin.Plugin;

import java.util.Locale;

public final class BuiltinItemProperties {

    private BuiltinItemProperties() {}

    public static void register(Plugin plugin, ItemPropertyRegistry registry) {
        registry.register(plugin, ItemPropertyTypes.RARITY, value -> ItemPropertyTypes.Rarity.valueOf(requireString(value).toUpperCase(Locale.ROOT)));
        registry.register(plugin, ItemPropertyTypes.CATEGORY, value -> requireString(value).toLowerCase(Locale.ROOT), BuiltinItemProperties::validateCategory);
        registry.register(plugin, ItemPropertyTypes.USAGE_PERMISSION, value -> requireString(value).toLowerCase(Locale.ROOT), BuiltinItemProperties::validatePermission);
        registry.register(plugin, ItemPropertyTypes.PREVENT_DROPPING, BuiltinItemProperties::requireBoolean);
        registry.register(plugin, ItemPropertyTypes.PREVENT_CRAFTING, BuiltinItemProperties::requireBoolean);
        registry.register(plugin, ItemPropertyTypes.PREVENT_RENAMING, BuiltinItemProperties::requireBoolean);
    }

    private static String requireString(Object value) {
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("Expected a non-empty string: " + value);
        }

        return text.strip();
    }

    private static boolean requireBoolean(Object value) {
        if (!(value instanceof Boolean result)) {
            throw new IllegalArgumentException("Expected a boolean: " + value);
        }

        return result;
    }

    private static void validateCategory(String category) {
        if (!category.matches("[a-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("Invalid item category: " + category);
        }
    }

    private static void validatePermission(String permission) {
        if (permission.length() > 255 || !permission.matches("[a-z0-9_-]+(?:\\.[a-z0-9_-]+)*")) {
            throw new IllegalArgumentException("Invalid item usage permission: " + permission);
        }
    }
}