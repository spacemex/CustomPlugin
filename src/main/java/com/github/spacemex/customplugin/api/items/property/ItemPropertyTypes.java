package com.github.spacemex.customplugin.api.items.property;

import org.bukkit.NamespacedKey;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class ItemPropertyTypes {

    private ItemPropertyTypes() {}

    public enum Rarity {
        COMMON,
        UNCOMMON,
        RARE,
        EPIC,
        LEGENDARY,
        MYTHIC
    }

    public static final ItemPropertyType<Rarity> RARITY =
            create("rarity", Rarity.class);

    public static final ItemPropertyType<String> CATEGORY =
            create("category", String.class);

    public static final ItemPropertyType<String> USAGE_PERMISSION =
            create("usage-permission", String.class);

    public static final ItemPropertyType<Boolean> PREVENT_DROPPING =
            create("prevent-dropping", Boolean.class);

    public static final ItemPropertyType<Boolean> PREVENT_CRAFTING =
            create("prevent-crafting", Boolean.class);

    public static final ItemPropertyType<Boolean> PREVENT_RENAMING =
            create("prevent-renaming", Boolean.class);

    private static <T> ItemPropertyType<T> create(String path, Class<T> valueType) {
        return new ItemPropertyType<>(new NamespacedKey(PLUGIN_ID, path), valueType);
    }
}