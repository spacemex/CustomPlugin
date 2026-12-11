package com.github.spacemex.customplugin.feature.jobs.condition;

import com.github.spacemex.customplugin.api.jobs.condition.JobConditionRegistry;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionType;
import com.github.spacemex.customplugin.feature.jobs.protection.MobSpawnTracker;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Item;
import org.bukkit.entity.Sheep;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.plugin.Plugin;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class BuiltinJobConditions {

    private BuiltinJobConditions() {
    }

    public static void register(Plugin plugin, JobConditionRegistry registry, PlacedBlockTracker placedBlocks,
                                MobSpawnTracker mobs) {
        registry.register(plugin, type("caught-item", PlayerFishEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) ->
                    event.getCaught() instanceof Item item && materials.contains(item.getItemStack().getType());
        });

        registry.register(plugin, type("caught-item-present", PlayerFishEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> (event.getCaught() instanceof Item) == expected;
        });

        registry.register(plugin, type("sheared-sheep", PlayerShearEntityEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> (event.getEntity() instanceof Sheep) == expected;
        });

        registry.register(plugin, type("bred-animal", EntityBreedEvent.class),
                value -> {
                    boolean expected = requireBoolean(value);
                    return (context, event) -> (event.getEntity() instanceof Animals) == expected;
                });

        registry.register(plugin, type("harvested-item", PlayerHarvestBlockEvent.class), value -> {
            Set<Material> accepted = parseItemMaterials(value);
            return (context, event) ->
                    event.getItemsHarvested().stream().anyMatch(item -> item.getAmount() > 0 && accepted.contains(item.getType()));
        });

        registry.register(plugin, type("player-placed", BlockBreakEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> placedBlocks.isPlayerPlaced(event.getBlock()) == expected;
        });

        registry.register(plugin, type("mature-crop", BlockBreakEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> {
                if (!(event.getBlock().getBlockData() instanceof Ageable crop)) {
                    return false;
                }

                boolean mature = crop.getAge() == crop.getMaximumAge();
                return mature == expected;
            };
        });

        registry.register(plugin, type("harvest-material", PlayerHarvestBlockEvent.class), value -> {
            Set<Material> materials = parseBlockMaterials(value);
            return (context, event) -> materials.contains(event.getHarvestedBlock().getType());
        });

        registry.register(plugin, type("harvest-minimum-crop-age", PlayerHarvestBlockEvent.class), value -> {
            int minimum = requireInteger(value, 0);
            return (context, event) ->
                    event.getHarvestedBlock().getBlockData() instanceof Ageable crop && crop.getAge() >= minimum;
        });

        registry.register(plugin, type("minimum-crop-age", BlockBreakEvent.class), value -> {
            int minimum = requireInteger(value, 0);
            return (context, event) ->
                    event.getBlock().getBlockData() instanceof Ageable crop && crop.getAge() >= minimum;
        });

        registry.register(plugin, type("material", BlockBreakEvent.class), value -> {
            Set<Material> materials = parseBlockMaterials(value);
            return (context, event) -> materials.contains(event.getBlock().getType());
        });

        registry.register(plugin, type("material-tag", BlockBreakEvent.class), value -> {
            Set<Material> materials = parseBlockTags(value);
            return (context, event) -> materials.contains(event.getBlock().getType());
        });

        registry.register(plugin, type("hostile", EntityDeathEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> (event.getEntity() instanceof Enemy) == expected;
        });

        registry.register(plugin, type("mob-reward-eligible", EntityDeathEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) ->
                    mobs.isRewardEligible(event.getEntity()) == expected;
        });

        registry.register(plugin, type("permission", Event.class), value -> {
            String permission = requireString(value);
            return (context, event) -> context.player().hasPermission(permission);
        });

        registry.register(plugin, type("world", Event.class), value -> {
            Set<String> worlds = Set.copyOf(requireStrings(value));
            return (context, event) -> worlds.contains(context.player().getWorld().getName());
        });


        registry.register(plugin, type("minimum-job-level", Event.class), value -> {
            int minimum = requireInteger(value, 1);
            return (context, event) -> context.progress().level() >= minimum;
        });
    }

    private static <E extends Event> JobConditionType<E> type(String path, Class<E> eventType) {
        return new JobConditionType<>(new NamespacedKey("customplugin", path), eventType);
    }

    private static boolean requireBoolean(Object value) {
        if (value instanceof Boolean result) {
            return result;
        }

        throw new IllegalArgumentException("Expected a boolean, received: " + value);
    }

    private static String requireString(Object value) {
        if (value instanceof String result && !result.isBlank()) {
            return result.trim();
        }

        throw new IllegalArgumentException("Expected a non-empty string, received: " + value);
    }

    private static List<String> requireStrings(Object value) {
        if (value instanceof String string) {
            return List.of(requireString(string));
        }

        if (value instanceof List<?> list && !list.isEmpty()) {
            return list.stream().map(BuiltinJobConditions::requireString).toList();
        }

        throw new IllegalArgumentException("Expected a string or non-empty list: " + value);
    }

    private static int requireInteger(Object value, int minimum) {
        int result;

        try {
            result = new BigDecimal(String.valueOf(value)).intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Expected a whole number: " + value, e);
        }

        if (result < minimum) {
            throw new IllegalArgumentException("Expected a value of at least " + minimum);
        }

        return result;
    }

    private static Set<Material> parseBlockMaterials(Object value) {
        Set<Material> materials = new HashSet<>();

        for (String name : requireStrings(value)) {
            Material material = Material.matchMaterial(name);

            if (material == null || !material.isBlock()) {
                throw new IllegalArgumentException("Invalid block material: " + name);
            }

            materials.add(material);
        }

        return Set.copyOf(materials);
    }

    private static Set<Material> parseBlockTags(Object value) {
        Set<Material> materials = new HashSet<>();

        for (String name : requireStrings(value)) {
            String normalized = name.startsWith("#") ? name.substring(1) : name;
            NamespacedKey key = NamespacedKey.fromString(normalized);

            if (key == null) {
                throw new IllegalArgumentException("Invalid block tag: " + name);
            }

            Tag<Material> tag = Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);

            if (tag == null) {
                throw new IllegalArgumentException("Unknown block tag: " + name);
            }

            materials.addAll(tag.getValues());
        }

        return Set.copyOf(materials);
    }

    private static Set<Material> parseItemMaterials(Object value) {
        Set<Material> materials = new HashSet<>();

        for (String name : requireStrings(value)) {
            Material material = Material.matchMaterial(name);

            if (material == null || !material.isItem() || material.isAir()) {
                throw new IllegalArgumentException("Invalid item material: " + name);
            }

            materials.add(material);
        }

        return Set.copyOf(materials);
    }
}