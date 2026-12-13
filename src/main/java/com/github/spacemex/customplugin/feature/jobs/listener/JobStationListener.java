package com.github.spacemex.customplugin.feature.jobs.listener;

import com.github.spacemex.customplugin.api.jobs.event.JobStationResultEvent;
import com.github.spacemex.customplugin.api.jobs.event.JobStationResultEvent.Station;
import org.bukkit.GameMode;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class JobStationListener implements Listener {

    private final Plugin plugin;
    private final Map<UUID, Object> pending = new HashMap<>();

    public JobStationListener(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        UUID playerId = player.getUniqueId();

        if (pending.remove(playerId) != null) {
            return;
        }

        if (player.getGameMode() != GameMode.SURVIVAL) {
            return;
        }

        if (event.getClick() != ClickType.LEFT || event.getAction() != InventoryAction.PICKUP_ALL
                || event.getSlotType() != InventoryType.SlotType.RESULT || !isEmpty(event.getCursor())) {
            return;
        }

        var view = event.getView();
        Inventory top = view.getTopInventory();

        int resultSlot = event.getRawSlot();

        if (resultSlot < 0 || resultSlot >= top.getSize()) {
            return;
        }

        Station station = resolveStation(event, top);

        if (station == null) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();

        if (isEmpty(clicked)) {
            return;
        }

        ItemStack result = clicked.clone();
        Map<Integer, ItemStack> inputs = new HashMap<>();

        for (int slot = 0; slot < top.getSize(); slot++) {
            if (slot == resultSlot) {
                continue;
            }

            ItemStack input = top.getItem(slot);

            if (!isEmpty(input)) {
                inputs.put(slot, input.clone());
            }
        }

        if (inputs.isEmpty()) {
            return;
        }

        Object token = new Object();
        pending.put(playerId, token);

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!pending.remove(playerId, token)) {
                return;
            }

            if (event.isCancelled() || !player.isOnline() || player.getGameMode() != GameMode.SURVIVAL) {
                return;
            }

            if (!player.getOpenInventory().equals(view)) {
                return;
            }

            ItemStack cursor = view.getCursor();

            if (isEmpty(cursor) || !result.equals(cursor)) {
                return;
            }

            if (!hasConsumedInput(top, inputs)) {
                return;
            }

            plugin.getServer().getPluginManager().callEvent(new JobStationResultEvent(player, station, result));
        });
    }

    private Station resolveStation(InventoryClickEvent event, Inventory top) {
        if (event instanceof CraftItemEvent) {
            return Station.CRAFTING;
        }

        if (event instanceof SmithItemEvent) {
            return Station.SMITHING;
        }

        if (top.getType() == InventoryType.ANVIL) {
            return Station.ANVIL;
        }

        if (top instanceof MerchantInventory merchant && merchant.getMerchant() instanceof AbstractVillager) {
            return Station.MERCHANT;
        }

        return null;
    }

    private boolean hasConsumedInput(Inventory inventory, Map<Integer, ItemStack> inputs) {
        for (var entry : inputs.entrySet()) {
            ItemStack before = entry.getValue();
            ItemStack after = inventory.getItem(entry.getKey());

            if (isEmpty(after) || !before.isSimilar(after) || after.getAmount() < before.getAmount()) {
                return true;
            }
        }

        return false;
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir() || item.getAmount() <= 0;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        pending.remove(event.getWhoClicked().getUniqueId());
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }
}