package com.github.spacemex.customplugin.feature.items.condition;

import com.github.spacemex.customplugin.api.items.condition.ItemConditionRegistry;
import com.github.spacemex.customplugin.api.items.condition.ItemConditions;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class BuiltinItemConditions {

    private BuiltinItemConditions() {
    }

    public static void register(Plugin plugin, ItemConditionRegistry registry) {

        registry.register(plugin, ItemConditions.MINIMUM_MISSING_HEALTH, value -> decimal(value).doubleValue(), value -> {
            if (!Double.isFinite(value) || value < 0.0 || value > 1024.0) {
                throw new IllegalArgumentException("Invalid minimum missing health");
            }
        }, (context, minimum) -> {
            if (minimum == 0.0) {
                return true;
            }

            var attribute = context.player().getAttribute(Attribute.MAX_HEALTH);
            return attribute != null && attribute.getValue() - context.player().getHealth() >= minimum;
        });

        registry.register(plugin, ItemConditions.PERMISSION, BuiltinItemConditions::requireString,
                BuiltinItemConditions::validatePermission,
                (context, permission) -> context.player().hasPermission(permission));

        registry.register(plugin, ItemConditions.SNEAKING, BuiltinItemConditions::requireBoolean, value -> {
        }, (context, expected) -> context.player().isSneaking() == expected);

        registry.register(plugin, ItemConditions.WORLD, BuiltinItemConditions::parseWorlds, value -> {
        }, (context, worlds) -> worlds.values().contains(context.player().getWorld().getName()));

        registry.register(plugin, ItemConditions.MINIMUM_FOOD_LEVEL, BuiltinItemConditions::requireInteger,
                value -> validateRange(value, 0, 20),
                (context, minimum) -> context.player().getFoodLevel() >= minimum);

        registry.register(plugin, ItemConditions.MINIMUM_MISSING_FOOD, BuiltinItemConditions::requireInteger, value ->
                        validateRange(value, 0, 20),
                (context, minimum) -> 20 - context.player().getFoodLevel() >= minimum);

        registry.register(plugin, ItemConditions.MINIMUM_PLAYER_LEVEL, BuiltinItemConditions::requireInteger, value ->
                validateRange(value, 0, Integer.MAX_VALUE), (context, minimum) -> context.player().getLevel() >= minimum);

        registry.register(plugin, ItemConditions.HAS_POTION_EFFECT, BuiltinItemConditions::parsePotionEffect, value -> {
        }, (context, effect) -> context.player().hasPotionEffect(effect));

        registry.register(plugin, ItemConditions.MISSING_POTION_EFFECT, BuiltinItemConditions::parsePotionEffect, value -> {
        }, (context, effect) -> !context.player().hasPotionEffect(effect));
    }

    private static PotionEffectType parsePotionEffect(Object value) {
        NamespacedKey id = NamespacedKey.fromString(requireString(value));
        PotionEffectType effect = id == null ? null : Registry.EFFECT.get(id);

        if (effect == null) {
            throw new IllegalArgumentException("Unknown potion effect: " + value);
        }

        return effect;
    }

    private static ItemConditions.WorldNames parseWorlds(Object value) {
        Set<String> names = new LinkedHashSet<>();

        if (value instanceof String text) {
            names.add(requireString(text));
        } else if (value instanceof List<?> entries) {
            for (Object entry : entries) {
                names.add(requireString(entry));
            }
        } else {
            throw new IllegalArgumentException("Expected a world name or list of world names");
        }

        return new ItemConditions.WorldNames(names);
    }

    private static void validatePermission(String value) {
        if (value.length() > 255 || !value.matches("[a-z0-9_-]+(?:\\.[a-z0-9_-]+)*")) {
            throw new IllegalArgumentException("Invalid permission: " + value);
        }
    }

    private static BigDecimal decimal(Object value) {
        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Expected a numeric value: " + value);
        }

        return new BigDecimal(value.toString());
    }

    private static int requireInteger(Object value) {
        return decimal(value).intValueExact();
    }

    private static boolean requireBoolean(Object value) {
        if (!(value instanceof Boolean result)) {
            throw new IllegalArgumentException("Expected a boolean: " + value);
        }

        return result;
    }

    private static String requireString(Object value) {
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("Expected a non-empty string");
        }

        return text.strip();
    }

    private static void validateRange(int value, int minimum, int maximum) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException("Expected a value between " + minimum + " and " + maximum);
        }
    }
}