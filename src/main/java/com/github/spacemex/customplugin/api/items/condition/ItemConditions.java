package com.github.spacemex.customplugin.api.items.condition;

import org.bukkit.NamespacedKey;
import org.bukkit.potion.PotionEffectType;

import java.util.Set;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class ItemConditions {

    private ItemConditions() {
    }

    public static final ItemConditionType<Double> MINIMUM_MISSING_HEALTH;
    public static final ItemConditionType<String> PERMISSION;
    public static final ItemConditionType<Boolean> SNEAKING;
    public static final ItemConditionType<WorldNames> WORLD;
    public static final ItemConditionType<Integer> MINIMUM_FOOD_LEVEL;
    public static final ItemConditionType<Integer> MINIMUM_MISSING_FOOD;
    public static final ItemConditionType<Integer> MINIMUM_PLAYER_LEVEL;
    public static final ItemConditionType<PotionEffectType> HAS_POTION_EFFECT;
    public static final ItemConditionType<PotionEffectType> MISSING_POTION_EFFECT;

    private static <T> ItemConditionType<T> type(String path, Class<T> valueType) {
        return new ItemConditionType<>(new NamespacedKey(PLUGIN_ID, path), valueType);
    }

    public record WorldNames(Set<String> values) {
        public WorldNames {
            values = Set.copyOf(values);

            if (values.isEmpty() || values.size() > 64) {
                throw new IllegalArgumentException("Expected 1 to 64 world names");
            }

            for (String name : values) {
                if (name.isBlank() || name.length() > 255) {
                    throw new IllegalArgumentException("Invalid world name: " + name);
                }
            }
        }
    }

    static {
        MINIMUM_MISSING_HEALTH = type("minimum-missing-health", Double.class);
        PERMISSION = type("permission", String.class);
        SNEAKING = type("sneaking", Boolean.class);
        WORLD = type("world", WorldNames.class);
        MINIMUM_FOOD_LEVEL = type("minimum-food-level", Integer.class);
        MINIMUM_MISSING_FOOD = type("minimum-missing-food", Integer.class);
        MINIMUM_PLAYER_LEVEL = type("minimum-player-level", Integer.class);
        HAS_POTION_EFFECT = type("has-potion-effect", PotionEffectType.class);
        MISSING_POTION_EFFECT = type("missing-potion-effect", PotionEffectType.class);
    }
}