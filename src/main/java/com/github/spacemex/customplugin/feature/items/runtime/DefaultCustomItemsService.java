package com.github.spacemex.customplugin.feature.items.runtime;

import com.github.spacemex.customplugin.api.items.CustomItem;
import com.github.spacemex.customplugin.api.items.CustomItemsService;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.*;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class DefaultCustomItemsService implements CustomItemsService, Listener {

    private static final NamespacedKey ITEM_ID = new NamespacedKey(PLUGIN_ID, "item_id");
    private final Map<NamespacedKey, RegisteredItem> items = new LinkedHashMap<>();

    @Override
    public void registerItem(Plugin owner, CustomItem item) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(item);

        if (!owner.isEnabled()) {
            throw new IllegalStateException("Item provider is disabled: " + owner.getName());
        }

        if (items.containsKey(item.id())) {
            throw new IllegalArgumentException("Custom item already registered: " + item.id());
        }

        if (getItemId(item.template()).isPresent()) {
            throw new IllegalArgumentException("Custom item template already has an identifier");
        }

        items.put(item.id(), new RegisteredItem(owner, item));
    }

    @Override
    public boolean unregisterItem(Plugin owner, NamespacedKey id) {
        requireMainThread();
        RegisteredItem registered = items.get(id);

        if (registered == null || registered.owner() != owner) {
            return false;
        }

        items.remove(id);

        return true;
    }

    @Override
    public void unregisterItems(Plugin owner) {
        requireMainThread();
        items.values().removeIf(registered -> registered.owner() == owner);
    }

    @Override
    public Optional<CustomItem> getItem(NamespacedKey id) {
        requireMainThread();
        return Optional.ofNullable(items.get(id)).filter(registered -> registered.owner().isEnabled()).map(RegisteredItem::item);
    }

    @Override
    public Collection<CustomItem> getItems() {
        requireMainThread();
        return items.values().stream().filter(registered -> registered.owner().isEnabled()).map(RegisteredItem::item).toList();
    }

    @Override
    public boolean isRegistered(NamespacedKey id) {
        return getItem(id).isPresent();
    }

    @Override
    public ItemStack createItem(NamespacedKey id, int amount) {
        requireMainThread();

        CustomItem definition = getItem(id).orElseThrow(() -> new IllegalArgumentException("Unknown custom item: " + id));
        ItemStack stack = definition.template();

        if (amount < 1 || amount > stack.getMaxStackSize()) {
            throw new IllegalArgumentException("Item amount must be between 1 and " + stack.getMaxStackSize());
        }

        var meta = stack.getItemMeta();

        if (meta == null) {
            throw new IllegalStateException("Custom item does not support metadata: " + id);
        }

        meta.getPersistentDataContainer().set(ITEM_ID, PersistentDataType.STRING, id.toString());

        if (!stack.setItemMeta(meta)) {
            throw new IllegalStateException("Failed to apply custom item identity: " + id);
        }

        stack.setAmount(amount);

        return stack;
    }

    @Override
    public Optional<NamespacedKey> getItemId(ItemStack stack) {
        requireMainThread();
        if (stack == null || stack.getType().isAir() || stack.getAmount() <= 0 || !stack.hasItemMeta()) {
            return Optional.empty();
        }

        var meta = stack.getItemMeta();

        if (meta == null) {
            return Optional.empty();
        }

        String value = meta.getPersistentDataContainer().get(ITEM_ID, PersistentDataType.STRING);

        if (value == null || value.length() > 255 || !value.contains(":")) {
            return Optional.empty();
        }

        NamespacedKey id = NamespacedKey.fromString(value);

        if (id == null || !id.toString().equals(value)) {
            return Optional.empty();
        }

        return Optional.of(id);
    }

    @Override
    public Optional<CustomItem> identify(ItemStack stack) {
        requireMainThread();
        return getItemId(stack).flatMap(this::getItem).filter(item -> item.material() == stack.getType());
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        unregisterItems(event.getPlugin());
    }

    public void shutdown() {
        requireMainThread();
        items.clear();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Custom items must be managed on the server thread");
        }
    }

    private record RegisteredItem(Plugin owner, CustomItem item) {
    }
}