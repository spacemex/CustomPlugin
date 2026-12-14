package com.github.spacemex.customplugin.feature.jobs.condition;

import com.github.spacemex.customplugin.api.jobs.condition.JobConditionType;
import com.github.spacemex.customplugin.api.jobs.event.JobBiomeVisitEvent;
import com.github.spacemex.customplugin.api.jobs.event.JobStationResultEvent;
import com.github.spacemex.customplugin.api.jobs.registration.JobRegistrar;
import com.github.spacemex.customplugin.api.jobs.registration.RegisterComponent;
import com.github.spacemex.customplugin.api.jobs.registration.RegistrationPhase;
import com.github.spacemex.customplugin.feature.jobs.protection.MobSpawnTracker;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.*;
import org.bukkit.block.data.Ageable;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.*;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class BuiltinJobConditions {

    private final PlacedBlockTracker placedBlocks;
    private final MobSpawnTracker mobs;

    public BuiltinJobConditions(PlacedBlockTracker placedBlocks, MobSpawnTracker mobs) {
        this.placedBlocks = Objects.requireNonNull(placedBlocks);
        this.mobs = Objects.requireNonNull(mobs);
    }

    @RegisterComponent(RegistrationPhase.CONDITION)
    public void registerBaseConditions(JobRegistrar registrar) {
        registrar.condition(type("caught-item", PlayerFishEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) ->
                    event.getCaught() instanceof Item item && materials.contains(item.getItemStack().getType());
        });

        registrar.condition(type("caught-item-present", PlayerFishEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> (event.getCaught() instanceof Item) == expected;
        });

        registrar.condition(type("sheared-sheep", PlayerShearEntityEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> (event.getEntity() instanceof Sheep) == expected;
        });

        registrar.condition(type("bred-animal", EntityBreedEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> (event.getEntity() instanceof Animals) == expected;
        });

        registrar.condition(type("mature-crop", BlockBreakEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> {
                if (!(event.getBlock().getBlockData() instanceof Ageable crop)) {
                    return false;
                }

                boolean mature = crop.getAge() == crop.getMaximumAge();
                return mature == expected;
            };
        });

        registrar.condition(type("harvest-material", PlayerHarvestBlockEvent.class), value -> {
            Set<Material> materials = parseBlockMaterials(value);
            return (context, event) -> materials.contains(event.getHarvestedBlock().getType());
        });

        registrar.condition(type("harvest-minimum-crop-age", PlayerHarvestBlockEvent.class), value -> {
            int minimum = requireInteger(value, 0);
            return (context, event) ->
                    event.getHarvestedBlock().getBlockData() instanceof Ageable crop && crop.getAge() >= minimum;
        });

        registrar.condition(type("minimum-crop-age", BlockBreakEvent.class), value -> {
            int minimum = requireInteger(value, 0);
            return (context, event) ->
                    event.getBlock().getBlockData() instanceof Ageable crop && crop.getAge() >= minimum;
        });

        registrar.condition(type("material", BlockBreakEvent.class), value -> {
            Set<Material> materials = parseBlockMaterials(value);
            return (context, event) -> materials.contains(event.getBlock().getType());
        });

        registrar.condition(type("material-tag", BlockBreakEvent.class), value -> {
            Set<Material> materials = parseBlockTags(value);
            return (context, event) -> materials.contains(event.getBlock().getType());
        });
    }

    @RegisterComponent(RegistrationPhase.CONDITION)
    public void registerStationConditions(JobRegistrar registrar) {
        registrar.condition(type("station-result", JobStationResultEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> materials.contains(event.getResult().getType());
        });

        registrar.condition(type("minimum-result-amount", JobStationResultEvent.class), value -> {
            int minimum = requireInteger(value, 1);
            return (context, event) -> event.getResult().getAmount() >= minimum;
        });
    }

    @RegisterComponent(RegistrationPhase.CONDITION)
    public void registerBiomeConditions(JobRegistrar registrar) {
        registrar.condition(type("biome", JobBiomeVisitEvent.class), value -> {
            Set<NamespacedKey> biomes = parseKeys(value);
            return (context, event) -> biomes.contains(event.getBiome());
        });

        registrar.condition(type("from-biome", JobBiomeVisitEvent.class), value -> {
            Set<NamespacedKey> biomes = parseKeys(value);
            return (context, event) -> event.getPreviousBiome() != null
                    && biomes.contains(event.getPreviousBiome());
        });

        registrar.condition(type("first-discovery", JobBiomeVisitEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> event.isFirstDiscovery() == expected;
        });
    }

    @RegisterComponent(RegistrationPhase.CONDITION)
    public void registerBuildingConditions(JobRegistrar registrar) {
        registrar.condition(type("placed-material", BlockPlaceEvent.class), value -> {
            Set<Material> materials = parseBlockMaterials(value);
            return (context, event) -> materials.contains(event.getBlockPlaced().getType());
        });

        registrar.condition(type("fertilized-material", BlockFertilizeEvent.class), value -> {
            Set<Material> materials = parseBlockMaterials(value);
            return (context, event) -> materials.contains(event.getBlock().getType());
        });

        registrar.condition(type("bucket-material", PlayerBucketEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> materials.contains(event.getBucket());
        });

        registrar.condition(type("bucket-result", PlayerBucketEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> {
                ItemStack result = event.getItemStack();
                return result != null && materials.contains(result.getType());
            };
        });
    }

    @RegisterComponent(RegistrationPhase.CONDITION)
    public void registerCombatConditions(JobRegistrar registrar) {
        registrar.condition(type("entity-type", EntityEvent.class), value -> {
            Set<EntityType> entities = parseEntityTypes(value);
            return (context, event) -> entities.contains(event.getEntityType());
        });

        registrar.condition(type("minimum-damage", EntityDamageByEntityEvent.class), value -> {
            double minimum = requireNonNegativeDouble(value);
            return (context, event) -> event.getFinalDamage() >= minimum;
        });

        registrar.condition(type("damage-mob-eligible", EntityDamageByEntityEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> event.getEntity() instanceof LivingEntity entity
                    && mobs.isRewardEligible(entity) == expected;
        });

        registrar.condition(type("hostile", EntityDeathEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> (event.getEntity() instanceof Enemy) == expected;
        });

        registrar.condition(type("mob-reward-eligible", EntityDeathEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) ->
                    mobs.isRewardEligible(event.getEntity()) == expected;
        });
    }

    @RegisterComponent(RegistrationPhase.CONDITION)
    public void registerItemConditions(JobRegistrar registrar) {
        registrar.condition(type("broken-item", PlayerItemBreakEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> materials.contains(event.getBrokenItem().getType());
        });

        registrar.condition(type("crafted-item", CraftItemEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> materials.contains(event.getRecipe().getResult().getType());
        });

        registrar.condition(type("consumed-item", PlayerItemConsumeEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> materials.contains(event.getItem().getType());
        });

        registrar.condition(type("smelted-item", FurnaceExtractEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> materials.contains(event.getItemType());
        });

        registrar.condition(type("minimum-extracted-amount", FurnaceExtractEvent.class), value -> {
            int minimum = requireInteger(value, 1);
            return (context, event) -> event.getItemAmount() >= minimum;
        });

        registrar.condition(type("enchanted-item", EnchantItemEvent.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> materials.contains(event.getItem().getType());
        });

        registrar.condition(type("added-enchantment", EnchantItemEvent.class), value -> {
            Set<Enchantment> enchantments = parseEnchantments(value);
            return (context, event) -> event.getEnchantsToAdd().keySet().stream()
                    .anyMatch(enchantments::contains);
        });
    }

    @RegisterComponent(RegistrationPhase.CONDITION)
    public void registerExplorationConditions(JobRegistrar registrar) {
        registrar.condition(type("advancement", PlayerAdvancementDoneEvent.class), value -> {
            Set<NamespacedKey> advancements = parseKeys(value);
            return (context, event) -> advancements.contains(event.getAdvancement().getKey());
        });

        registrar.condition(type("from-world", PlayerChangedWorldEvent.class), value -> {
            Set<String> worlds = Set.copyOf(requireStrings(value));
            return (context, event) -> worlds.contains(event.getFrom().getName());
        });
    }

    @RegisterComponent(RegistrationPhase.CONDITION)
    public void registerPlayerConditions(JobRegistrar registrar) {
        registrar.condition(type("main-hand-material", Event.class), value -> {
            Set<Material> materials = parseItemMaterials(value);
            return (context, event) -> materials.contains(context.player().getInventory()
                    .getItemInMainHand().getType());
        });

        registrar.condition(type("main-hand-enchantment", Event.class), value -> {
            Set<Enchantment> enchantments = parseEnchantments(value);
            return (context, event) -> {
                ItemStack item = context.player().getInventory().getItemInMainHand();
                return enchantments.stream().anyMatch(item::containsEnchantment);
            };
        });

        registrar.condition(type("missing-permission", Event.class), value -> {
            String permission = requireString(value);
            return (context, event) -> !context.player().hasPermission(permission);
        });

        registrar.condition(type("maximum-job-level", Event.class), value -> {
            int maximum = requireInteger(value, 1);
            return (context, event) -> context.progress().level() <= maximum;
        });

        registrar.condition(type("exact-job-level", Event.class), value -> {
            int level = requireInteger(value, 1);
            return (context, event) -> context.progress().level() == level;
        });

        registrar.condition(type("minimum-job-level", Event.class), value -> {
            int minimum = requireInteger(value, 1);
            return (context, event) -> context.progress().level() >= minimum;
        });

        registrar.condition(type("world", Event.class), value -> {
            Set<String> worlds = Set.copyOf(requireStrings(value));
            return (context, event) -> worlds.contains(context.player().getWorld().getName());
        });

        registrar.condition(type("permission", Event.class), value -> {
            String permission = requireString(value);
            return (context, event) -> context.player().hasPermission(permission);
        });

        registrar.condition(type("player-placed", BlockBreakEvent.class), value -> {
            boolean expected = requireBoolean(value);
            return (context, event) -> placedBlocks.isPlayerPlaced(event.getBlock()) == expected;
        });

        registrar.condition(type("harvested-item", PlayerHarvestBlockEvent.class), value -> {
            Set<Material> accepted = parseItemMaterials(value);
            return (context, event) ->
                    event.getItemsHarvested().stream().anyMatch(item -> item.getAmount() > 0 && accepted.contains(item.getType()));
        });
    }

    private static Set<NamespacedKey> parseKeys(Object value) {
        Set<NamespacedKey> keys = new HashSet<>();

        for (String name : requireStrings(value)) {
            String normalized = name.toLowerCase(Locale.ROOT);
            NamespacedKey key = NamespacedKey.fromString(normalized);

            if (key == null) {
                throw new IllegalArgumentException("Invalid namespaced key: " + name);
            }

            keys.add(key);
        }

        return Set.copyOf(keys);
    }

    private static Set<EntityType> parseEntityTypes(Object value) {
        Set<EntityType> entities = new HashSet<>();

        for (NamespacedKey key : parseKeys(value)) {
            EntityType type = Registry.ENTITY_TYPE.get(key);

            if (type == null) {
                throw new IllegalArgumentException("Unknown entity type: " + key);
            }

            entities.add(type);
        }

        return Set.copyOf(entities);
    }

    private static Set<Enchantment> parseEnchantments(Object value) {
        Set<Enchantment> enchantments = new HashSet<>();

        for (NamespacedKey key : parseKeys(value)) {
            Enchantment enchantment = Registry.ENCHANTMENT.get(key);

            if (enchantment == null) {
                throw new IllegalArgumentException("Unknown enchantment: " + key);
            }

            enchantments.add(enchantment);
        }

        return Set.copyOf(enchantments);
    }

    private static double requireNonNegativeDouble(Object value) {
        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Expected a numeric value: " + value);
        }

        double result;

        try {
            result = new BigDecimal(value.toString()).doubleValue();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid numeric value: " + value, e);
        }

        if (!Double.isFinite(result) || result < 0.0) {
            throw new IllegalArgumentException("Expected a finite non-negative number");
        }

        return result;
    }

    private static <E extends Event> JobConditionType<E> type(String path, Class<E> eventType) {
        return new JobConditionType<>(new NamespacedKey(PLUGIN_ID, path), eventType);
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