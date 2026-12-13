package com.github.spacemex.customplugin.api.jobs.reward.data;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record ItemRewardData(List<ItemStack> items) {

    public static final int MAX_ITEMS = 64;

    public ItemRewardData {
        Objects.requireNonNull(items);

        if (items.isEmpty()) {
            throw new IllegalArgumentException("Item reward cannot be empty");
        }

        if (items.size() > MAX_ITEMS) {
            throw new IllegalArgumentException("Too many items in reward");
        }

        List<ItemStack> copies = new ArrayList<>();

        for (ItemStack item : items) {
            Objects.requireNonNull(item);

            if (item.getType().isAir() || !item.getType().isItem()) {
                throw new IllegalArgumentException("Invalid reward item: " + item.getType());
            }

            if (item.getAmount() < 1 || item.getAmount() > item.getMaxStackSize()) {
                throw new IllegalArgumentException("Invalid reward item amount: " + item.getAmount());
            }

            copies.add(item.clone());
        }

        items = List.copyOf(copies);
    }

    @Override
    public List<ItemStack> items() {
        return items.stream().map(ItemStack::clone).toList();
    }
}