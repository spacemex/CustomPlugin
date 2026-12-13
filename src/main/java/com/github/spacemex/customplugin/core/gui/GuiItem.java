package com.github.spacemex.customplugin.core.gui;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class GuiItem {

    private GuiItem() {
    }

    public static ItemStack of(Material material, String name, String... lore) {
        return of(material, name, List.of(lore));
    }

    public static ItemStack decorate(ItemStack template, String fallbackName, String... additionalLore) {
        return decorate(template, fallbackName, List.of(additionalLore));
    }

    public static ItemStack decorate(ItemStack template, String fallbackName, List<String> additionalLore) {
        ItemStack item = template.clone();
        var meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        if (!meta.hasDisplayName()) {
            meta.setDisplayName(fallbackName);
        }

        List<String> lore = new ArrayList<>();

        if (meta.hasLore()) {
            var existingLore = meta.getLore();

            if (existingLore != null) {
                lore.addAll(existingLore);
            }
        }

        if (!lore.isEmpty() && !additionalLore.isEmpty()) {
            lore.add("");
        }

        lore.addAll(additionalLore);
        meta.setLore(lore);
        item.setItemMeta(meta);

        return item;
    }

    public static ItemStack of(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);

        var meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        meta.setDisplayName(name);
        meta.setLore(List.copyOf(lore));

        item.setItemMeta(meta);

        return item;
    }
}