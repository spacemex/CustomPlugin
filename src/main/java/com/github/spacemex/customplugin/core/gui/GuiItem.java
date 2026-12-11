package com.github.spacemex.customplugin.core.gui;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class GuiItem {

    private GuiItem() {
    }

    public static ItemStack of(Material material, String name, String... lore) {
        return of(material, name, List.of(lore), false);
    }

    public static ItemStack of(Material material, String name, boolean glowing, String... lore) {
        return of(material, name, List.of(lore), glowing);
    }

    public static ItemStack of(Material material, String name, List<String> lore) {
        return of(material,name,lore,false);
    }

    public static ItemStack of(Material material, String name, List<String> lore, boolean glowing) {
        ItemStack item = new ItemStack(material);

        var meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        meta.setDisplayName(name);
        meta.setLore(List.copyOf(lore));

        if (glowing) {
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
            meta.addEnchant(Enchantment.UNBREAKING, 1, false);
        }

        item.setItemMeta(meta);

        return item;
    }
}