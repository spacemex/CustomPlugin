package com.github.spacemex.customplugin.api.items;

import com.github.spacemex.customplugin.api.items.ability.ItemAbility;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehavior;
import com.github.spacemex.customplugin.api.items.property.ItemProperties;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyType;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyTypes;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public record CustomItem(NamespacedKey id, ItemStack template, ItemProperties properties,
                         List<ItemBehavior<?>> behaviors, List<ItemAbility> abilities) {

    public CustomItem {
        Objects.requireNonNull(id);
        Objects.requireNonNull(template);
        Objects.requireNonNull(properties);

        if (id.toString().length() > 255) {
            throw new IllegalArgumentException("Custom item identifier exceeds 255 characters");
        }

        if (template.getType().isAir() || !template.getType().isItem()) {
            throw new IllegalArgumentException("Invalid custom item material");
        }

        template = template.clone();
        template.setAmount(1);

        behaviors = List.copyOf(behaviors);

        if (behaviors.size() > 32) {
            throw new IllegalArgumentException("An item cannot contain more than 32 behaviors");
        }

        abilities = List.copyOf(abilities);

        if (abilities.size() > 32) {
            throw new IllegalArgumentException("An item cannot contain more than 32 abilities");
        }

        Set<String> abilityIds = new HashSet<>();

        for (ItemAbility ability : abilities) {
            if (!abilityIds.add(ability.id())) {
                throw new IllegalArgumentException("Duplicate ability identifier: " + ability.id());
            }

            if (ability.consumeItem() > template.getMaxStackSize()) {
                throw new IllegalArgumentException("Ability cost exceeds the item's maximum stack size");
            }
        }

        for (var behavior : behaviors) {
            if (behavior.type().requiresAbility()) {
                throw new IllegalArgumentException("Behavior " + behavior.type().id() + " must be configured inside an ability");
            }
        }
    }

    public CustomItem(NamespacedKey id, ItemStack template) {
        this(id, template, ItemProperties.empty());
    }

    public CustomItem(NamespacedKey id, Material material) {
        this(id, new ItemStack(material));
    }

    public CustomItem(NamespacedKey id, Material material, ItemProperties properties) {
        this(id, new ItemStack(material), properties);
    }

    public CustomItem(NamespacedKey id, ItemStack template, ItemProperties properties) {
        this(id, template, properties, List.of());
    }

    public CustomItem(NamespacedKey id, Material material, ItemProperties properties, List<ItemBehavior<?>> behaviors) {
        this(id, new ItemStack(material), properties, behaviors);
    }

    public CustomItem(NamespacedKey id, ItemStack template, ItemProperties properties, List<ItemBehavior<?>> behaviors) {
        this(id, template, properties, behaviors, List.of());
    }

    public CustomItem(NamespacedKey id, Material material, ItemProperties properties, List<ItemBehavior<?>> behaviors, List<ItemAbility> abilities) {
        this(id, new ItemStack(material), properties, behaviors, abilities);
    }

    @Override
    public ItemStack template() {
        return template.clone();
    }

    public Material material() {
        return template.getType();
    }

    public int maxStackSize() {
        return template.getMaxStackSize();
    }

    public String displayName() {
        var meta = template.getItemMeta();

        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }

        return id.getKey();
    }

    public <T> Optional<T> getProperty(ItemPropertyType<T> type) {
        return properties.get(type);
    }

    public <T> T getProperty(ItemPropertyType<T> type, T fallback) {
        return properties.getOrDefault(type, fallback);
    }

    public ItemPropertyTypes.Rarity rarity() {
        return getProperty(ItemPropertyTypes.RARITY, ItemPropertyTypes.Rarity.COMMON);
    }

    public String category() {
        return getProperty(ItemPropertyTypes.CATEGORY, "miscellaneous");
    }
}