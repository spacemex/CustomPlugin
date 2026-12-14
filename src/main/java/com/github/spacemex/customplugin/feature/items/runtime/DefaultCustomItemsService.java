package com.github.spacemex.customplugin.feature.items.runtime;

import com.github.spacemex.customplugin.api.items.CustomItem;
import com.github.spacemex.customplugin.api.items.CustomItemsService;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehavior;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorRegistry;
import com.github.spacemex.customplugin.api.items.condition.ItemConditionRegistry;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyRegistry;
import com.github.spacemex.customplugin.feature.items.behavior.DefaultItemBehaviorRegistry;
import com.github.spacemex.customplugin.feature.items.condition.DefaultItemConditionRegistry;
import com.github.spacemex.customplugin.feature.items.property.DefaultItemPropertyRegistry;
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
    private final DefaultItemPropertyRegistry propertyRegistry = new DefaultItemPropertyRegistry();
    private final DefaultItemBehaviorRegistry behaviorRegistry = new DefaultItemBehaviorRegistry();
    private final DefaultItemConditionRegistry conditionRegistry = new DefaultItemConditionRegistry();

    @Override
    public void registerItem(Plugin owner, CustomItem item) {
        requireMainThread();
        validateRegistration(owner, item);

        if (items.containsKey(item.id())) {
            throw new IllegalArgumentException("Custom item already registered: " + item.id());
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

        if (!meta.getPersistentDataContainer().has(ITEM_ID, PersistentDataType.STRING)) {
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

    @Override
    public ItemPropertyRegistry properties() {
        return propertyRegistry;
    }

    @Override
    public ItemBehaviorRegistry behaviors() {
        return behaviorRegistry;
    }

    @Override
    public ItemConditionRegistry conditions() {
        return conditionRegistry;
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        Plugin owner = event.getPlugin();

        unregisterItems(event.getPlugin());

        propertyRegistry.unregisterAll(owner);
        behaviorRegistry.unregisterAll(owner);
        conditionRegistry.unregisterAll(owner);
    }

    public void shutdown() {
        requireMainThread();

        items.clear();

        propertyRegistry.shutdown();
        behaviorRegistry.shutdown();
        conditionRegistry.shutdown();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Custom items must be managed on the server thread");
        }
    }

    private void validateRegistration(Plugin owner, CustomItem item) {
        Objects.requireNonNull(owner);
        Objects.requireNonNull(item);

        if (!owner.isEnabled()) {
            throw new IllegalStateException("Item provider is disabled: " + owner.getName());
        }

        var meta = item.template().getItemMeta();

        if (meta == null) {
            throw new IllegalArgumentException("Custom item does not support metadata: " + item.id());
        }

        if (meta.getPersistentDataContainer().getKeys().contains(ITEM_ID)) {
            throw new IllegalArgumentException("Custom item template already has an identifier");
        }

        for (var property : item.properties().values().values()) {
            propertyRegistry.validate(property);
        }

        for (var behavior : item.behaviors()) {
            behaviorRegistry.validate(behavior);
        }

        for (var ability : item.abilities()) {
            for (var behavior : ability.behaviors()) {
                behaviorRegistry.validate(behavior);
            }
        }

        for (var ability : item.abilities()) {
            for (var condition : ability.conditions().values()) {
                conditionRegistry.validate(condition);
            }

            for (var behavior : ability.behaviors()) {
                behaviorRegistry.validate(behavior);
            }
        }
    }

    public void executeBehavior(ItemBehaviorContext context, ItemBehavior<?> behavior) {
        requireMainThread();
        behaviorRegistry.execute(context, behavior);
    }

    public void updateYamlItems(Plugin owner, Map<NamespacedKey, CustomItem> previousItems, Collection<CustomItem> replacements,
                                boolean apply) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(previousItems);
        Objects.requireNonNull(replacements);

        if (!owner.isEnabled()) {
            throw new IllegalStateException("Item provider is disabled");
        }

        Map<NamespacedKey, RegisteredItem> staged = new LinkedHashMap<>(items);

        for (var entry : previousItems.entrySet()) {
            NamespacedKey id = entry.getKey();
            RegisteredItem registered = staged.get(id);

            if (registered == null || registered.owner() != owner || registered.item() != entry.getValue()) {
                throw new IllegalStateException("Item registration changed unexpectedly: " + id);
            }

            staged.remove(id);
        }

        for (CustomItem item : replacements) {
            validateRegistration(owner, item);

            RegisteredItem existing = staged.putIfAbsent(item.id(), new RegisteredItem(owner, item));

            if (existing != null) {
                throw new IllegalArgumentException("Custom item identifier already registered: " + item.id());
            }
        }

        if (!apply) {
            return;
        }

        items.clear();
        items.putAll(staged);
    }

    private record RegisteredItem(Plugin owner, CustomItem item) {
    }
}