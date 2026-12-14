package com.github.spacemex.customplugin.feature.items.listener;

import com.github.spacemex.customplugin.api.items.CustomItemsService;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyType;
import com.github.spacemex.customplugin.api.items.property.ItemPropertyTypes;
import org.bukkit.ChatColor;
import org.bukkit.block.Crafter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public final class ItemRestrictionListener implements Listener {

    private final CustomItemsService items;

    public ItemRestrictionListener(CustomItemsService items) {
        this.items = Objects.requireNonNull(items);
    }


    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL) {
            return;
        }

        if (denyUsage(event.getPlayer(), event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (denyUsage(event.getPlayer(), getHandItem(event.getPlayer(), event.getHand()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (denyUsage(event.getPlayer(), getHandItem(event.getPlayer(), event.getHand()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();

        if (denyUsage(player, player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (denyUsage(event.getPlayer(), event.getItemInHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }

        if (event.getCause() != org.bukkit.event.entity.EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && event.getCause() != org.bukkit.event.entity.EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) {
            return;
        }

        if (denyUsage(player, player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onShootBow(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (denyUsage(player, event.getBow()) || denyUsage(player, event.getConsumable())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        if (denyUsage(event.getPlayer(), event.getItem())) {
            event.setCancelled(true);
        }
    }


    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack stack = event.getItemDrop().getItemStack();

        if (hasRestriction(stack, ItemPropertyTypes.PREVENT_DROPPING)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "This item cannot be dropped.");
        }
    }


    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        if (containsProtectedIngredient(event.getInventory().getMatrix())) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (containsProtectedIngredient(event.getInventory().getMatrix())) {
            event.setCancelled(true);
            event.getWhoClicked().sendMessage(ChatColor.RED + "A protected custom item " + "cannot be used in crafting.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafterCraft(CrafterCraftEvent event) {
        if (!(event.getBlock().getState() instanceof Crafter crafter)) {
            return;
        }

        if (containsProtectedIngredient(crafter.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }


    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        ItemStack input = event.getInventory().getItem(0);
        if (isRenameBlocked(input, event.getResult())) {
            event.setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAnvilResult(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory() instanceof AnvilInventory anvil)) {
            return;
        }

        if (event.getRawSlot() != 2) {
            return;
        }

        if (isRenameBlocked(anvil.getItem(0), event.getCurrentItem())) {
            event.setCancelled(true);
            event.getWhoClicked().sendMessage(ChatColor.RED + "This item cannot be renamed.");
        }
    }


    private boolean denyUsage(Player player, ItemStack stack) {
        var definition = items.identify(stack).orElse(null);

        if (definition == null || items.canUse(player, definition)) {
            return false;
        }

        player.sendMessage(ChatColor.RED + "You do not have permission to use this item.");

        return true;
    }

    private boolean hasRestriction(ItemStack stack, ItemPropertyType<Boolean> property) {
        return items.identify(stack).map(item -> item.getProperty(property, false)).orElse(false);
    }

    private boolean containsProtectedIngredient(ItemStack[] contents) {
        for (ItemStack stack : contents) {
            if (hasRestriction(stack, ItemPropertyTypes.PREVENT_CRAFTING)) {
                return true;
            }
        }

        return false;
    }

    private boolean isRenameBlocked(ItemStack input, ItemStack result) {
        if (result == null || result.getType().isAir()) {
            return false;
        }

        if (!hasRestriction(input, ItemPropertyTypes.PREVENT_RENAMING)) {
            return false;
        }

        return !Objects.equals(getDisplayName(input), getDisplayName(result));
    }

    private static String getDisplayName(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return null;
        }

        var meta = stack.getItemMeta();

        return meta != null && meta.hasDisplayName() ? meta.getDisplayName() : null;
    }

    private static ItemStack getHandItem(Player player, EquipmentSlot hand) {
        return hand == EquipmentSlot.OFF_HAND ? player.getInventory().getItemInOffHand() : player.getInventory().getItemInMainHand();
    }
}