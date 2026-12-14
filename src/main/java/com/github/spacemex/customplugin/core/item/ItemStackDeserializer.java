package com.github.spacemex.customplugin.core.item;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.math.BigDecimal;
import java.util.*;

@SuppressWarnings("all")
public final class ItemStackDeserializer {

    private static final Set<String> ITEM_FIELDS = Set.of(
            "material",
            "amount",
            "meta"
    );

    private static final Set<String> META_FIELDS = Set.of(
            "name",
            "lore",
            "unbreakable",
            "glint",
            "damage",
            "item-model",
            "custom-model-data",
            "enchantments",
            "flags",
            "max-stack-size",
            "hide-tooltip"
    );

    private ItemStackDeserializer() {
    }

    public static ItemStack deserialize(Object value) {
        if (value instanceof String material) {
            return new ItemStack(parseMaterial(material));
        }

        Map<?, ?> fields = requireMap(value, "item");

        validateFields(fields, ITEM_FIELDS);

        Material material = parseMaterial(requireString(fields.get("material")));
        ItemStack item = new ItemStack(material);

        if (fields.containsKey("meta")) {
            ItemMeta meta = item.getItemMeta();

            if (meta == null) {
                throw new IllegalArgumentException("Material does not support item metadata: " + material);
            }

            applyMeta(meta, requireMap(fields.get("meta"), "meta"));

            if (meta.hasMaxStackSize() && meta.getMaxStackSize() > item.getMaxStackSize()) {
                throw new IllegalArgumentException("Custom stack size cannot exceed the original material limit");
            }

            if (!item.setItemMeta(meta)) {
                throw new IllegalArgumentException("Unable to apply item metadata: " + material);
            }
        }

        int amount = fields.containsKey("amount") ? requireInteger(fields.get("amount")) : 1;

        if (amount < 1 || amount > item.getMaxStackSize()) {
            throw new IllegalArgumentException("Item amount must be between 1 and " + item.getMaxStackSize());
        }

        item.setAmount(amount);

        return item;
    }

    private static void applyMeta(ItemMeta meta, Map<?, ?> fields) {
        validateFields(fields, META_FIELDS);

        if (fields.containsKey("name")) {
            meta.setDisplayName(color(requireString(fields.get("name"))));
        }

        if (fields.containsKey("lore")) {
            meta.setLore(requireStrings(fields.get("lore")).stream().map(ItemStackDeserializer::color).toList());
        }

        if (fields.containsKey("unbreakable")) {
            meta.setUnbreakable(requireBoolean(fields.get("unbreakable")));
        }

        if (fields.containsKey("glint")) {
            meta.setEnchantmentGlintOverride(requireBoolean(fields.get("glint")));
        }

        if (fields.containsKey("item-model")) {
            meta.setItemModel(requireKey(fields.get("item-model")));
        }

        if (fields.containsKey("custom-model-data")) {
            int data = requireInteger(fields.get("custom-model-data"));

            float modelValue = data;

            if ((double) modelValue != (double) data) {
                throw new IllegalArgumentException("Custom model data cannot be represented exactly");
            }

            var component = meta.getCustomModelDataComponent();

            component.setFloats(List.of(modelValue));
            meta.setCustomModelDataComponent(component);
        }

        if (fields.containsKey("damage")) {
            if (!(meta instanceof Damageable damageable)) {
                throw new IllegalArgumentException("Item does not support damage metadata");
            }

            int damage = requireInteger(fields.get("damage"));

            if (damage < 0) {
                throw new IllegalArgumentException("Item damage cannot be negative");
            }

            damageable.setDamage(damage);
        }

        if (fields.containsKey("enchantments")) {
            applyEnchantments(meta, requireMap(fields.get("enchantments"), "enchantments"));
        }

        if (fields.containsKey("flags")) {
            for (String name : requireStrings(fields.get("flags"))) {
                ItemFlag flag = ItemFlag.valueOf(name.toUpperCase(Locale.ROOT));
                meta.addItemFlags(flag);
            }
        }

        if (fields.containsKey("max-stack-size")) {
            int maximum = requireInteger(fields.get("max-stack-size"));

            if (maximum < 1 || maximum > 99) {
                throw new IllegalArgumentException("Maximum stack size must be between 1 and 99");
            }

            meta.setMaxStackSize(maximum);
        }

        if (fields.containsKey("hide-tooltip")) {
            meta.setHideTooltip(requireBoolean(fields.get("hide-tooltip")));
        }
    }

    private static void applyEnchantments(ItemMeta meta, Map<?, ?> fields) {
        Set<NamespacedKey> seen = new HashSet<>();

        for (var entry : fields.entrySet()) {
            NamespacedKey key = requireKey(entry.getKey());

            if (!seen.add(key)) {
                throw new IllegalArgumentException("Duplicate enchantment: " + key);
            }

            var enchantment = Registry.ENCHANTMENT.get(key);

            if (enchantment == null) {
                throw new IllegalArgumentException("Unknown enchantment: " + key);
            }

            int level = requireInteger(entry.getValue());

            if (level < 1 || level > enchantment.getMaxLevel()) {
                throw new IllegalArgumentException("Invalid enchantment level: " + key + " " + level);
            }

            meta.addEnchant(enchantment, level, false);
        }
    }

    private static Material parseMaterial(String value) {
        Material material = Material.matchMaterial(value);

        if (material == null || material.isAir() || !material.isItem()) {
            throw new IllegalArgumentException("Invalid item material: " + value);
        }

        return material;
    }

    private static NamespacedKey requireKey(Object value) {
        String name = requireString(value);
        NamespacedKey key = NamespacedKey.fromString(name);

        if (key == null) {
            throw new IllegalArgumentException("Invalid namespaced key: " + name);
        }

        return key;
    }

    private static Map<?, ?> requireMap(Object value, String field) {
        if (value instanceof ConfigurationSection section) {
            return section.getValues(false);
        }

        if (value instanceof Map<?, ?> map) {
            return map;
        }

        throw new IllegalArgumentException("Expected a mapping for " + field);
    }

    private static String requireString(Object value) {
        if (!(value instanceof String string) || string.isBlank()) {
            throw new IllegalArgumentException("Expected a non-empty string: " + value);
        }

        return string;
    }

    private static List<String> requireStrings(Object value) {
        if (!(value instanceof List<?> list)) {
            throw new IllegalArgumentException("Expected a list of strings");
        }

        List<String> result = new ArrayList<>();

        for (Object entry : list) {
            if (!(entry instanceof String string)) {
                throw new IllegalArgumentException("Expected a string: " + entry);
            }

            result.add(string);
        }

        return List.copyOf(result);
    }

    private static boolean requireBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }

        throw new IllegalArgumentException("Expected a boolean: " + value);
    }

    private static int requireInteger(Object value) {
        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Expected a whole number: " + value);
        }

        try {
            return new BigDecimal(value.toString()).intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Invalid whole number: " + value, e);
        }
    }

    private static void validateFields(Map<?, ?> fields, Set<String> allowed) {
        for (Object key : fields.keySet()) {
            if (!(key instanceof String name) || !allowed.contains(name)) {
                throw new IllegalArgumentException("Unknown item property: " + key);
            }
        }
    }

    private static String color(String value) {
        return ChatColor.translateAlternateColorCodes('&', value);
    }
}