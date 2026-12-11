package com.github.spacemex.customplugin.core.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

public final class GuiSession implements InventoryHolder {

    private final UUID playerId;
    private final GuiMenu menu;
    private final Inventory inventory;

    private final Map<Integer, Consumer<Player>> buttons = new HashMap<>();

    private boolean clickPending;

    GuiSession(Player player, GuiMenu menu) {
        this.playerId = player.getUniqueId();
        this.menu = Objects.requireNonNull(menu);

        int size = menu.getSize();

        if (size < 9 || size > 54 || size % 9 != 0) {
            throw new IllegalArgumentException("Inventory size must be a multiple of 9 between 9 and 54");
        }

        this.inventory = Bukkit.createInventory(this, size, menu.getTitle());
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public GuiMenu getMenu() {
        return menu;
    }

    @Override
    public @NonNull Inventory getInventory() {
        return inventory;
    }

    public int getSize() {
        return inventory.getSize();
    }

    public void setItem(int slot, ItemStack item) {
        validateSlot(slot);
        buttons.remove(slot);
        inventory.setItem(slot, (item == null) ? null : item.clone());
    }

    public void setButton(int slot, ItemStack item, Consumer<Player> handler) {
        Objects.requireNonNull(item);
        Objects.requireNonNull(handler);

        setItem(slot, item);
        buttons.put(slot, handler);
    }

    public void fill(int fromInclusive, int toExclusive, ItemStack item) {
        if (fromInclusive < 0 || toExclusive > getSize() || fromInclusive > toExclusive) {
            throw new IllegalArgumentException("Invalid inventory slot range");
        }

        for (int slot = fromInclusive; slot < toExclusive; slot++) {
            setItem(slot, item);
        }
    }

    Consumer<Player> getButton(int slot) {
        return buttons.get(slot);
    }

    boolean isClickPending() {
        return clickPending;
    }

    void setClickPending(boolean clickPending) {
        this.clickPending = clickPending;
    }

    void render(Player player) {
        inventory.clear();
        buttons.clear();

        menu.render(this, player);
    }

    private void validateSlot(int slot) {
        if (slot < 0 || slot >= getSize()) {
            throw new IndexOutOfBoundsException("Invalid inventory slot: " + slot);
        }
    }
}
