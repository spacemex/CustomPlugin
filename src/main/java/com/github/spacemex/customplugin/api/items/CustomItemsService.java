package com.github.spacemex.customplugin.api.items;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorRegistry;
import com.github.spacemex.customplugin.api.items.condition.ItemConditionRegistry;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyRegistry;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyTypes;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.Optional;

/**
 * Public API for registered custom items.
 * <p>
 * All operations must run on the server thread.
 */
public interface CustomItemsService {

    void registerItem(Plugin owner, CustomItem item);

    boolean unregisterItem(Plugin owner, NamespacedKey id);

    void unregisterItems(Plugin owner);

    Optional<CustomItem> getItem(NamespacedKey id);

    Collection<CustomItem> getItems();

    boolean isRegistered(NamespacedKey id);

    /**
     * Creates an independent custom item stack.
     *
     * @throws IllegalArgumentException if the item is unknown or the requested amount is invalid.
     */
    ItemStack createItem(NamespacedKey id, int amount);

    /**
     * Reads the persistent identifier from an item.
     * <p>
     * The returned identifier may belong to an item that
     * is no longer registered.
     */
    Optional<NamespacedKey> getItemId(ItemStack stack);

    /**
     * Resolves an item stack to its currently registered
     * definition.
     */
    Optional<CustomItem> identify(ItemStack stack);

    ItemPropertyRegistry properties();

    ItemBehaviorRegistry behaviors();

    ItemConditionRegistry conditions();

    default ItemStack createItem(NamespacedKey id) {
        return createItem(id, 1);
    }

    default boolean isCustomItem(ItemStack stack) {
        return identify(stack).isPresent();
    }

    default boolean isCustomItem(ItemStack stack, NamespacedKey id) {
        return identify(stack).map(item -> item.id().equals(id)).orElse(false);
    }

    default boolean canUse(Player player, CustomItem item) {
        return item.getProperty(ItemPropertyTypes.USAGE_PERMISSION).map(player::hasPermission).orElse(true);
    }
}