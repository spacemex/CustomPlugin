package com.github.spacemex.customplugin.feature.jobs.reward;

import com.github.spacemex.customplugin.api.jobs.reward.data.ItemRewardData;
import com.github.spacemex.customplugin.core.item.ItemStackDeserializer;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class BuiltinRewardDeserializers {

    private BuiltinRewardDeserializers() {}

    public static BigDecimal money(Object value) {
        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Expected a numeric money value: " + value);
        }

        BigDecimal amount;

        try {
            amount = new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid money value: " + value, e);
        }

        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Money reward cannot be negative");
        }

        return amount;
    }

    public static ItemRewardData items(Object value) {
        if (!(value instanceof List<?> entries)) {
            throw new IllegalArgumentException("Expected a list of reward items");
        }

        if (entries.isEmpty()) {
            throw new IllegalArgumentException("Item reward cannot be empty");
        }

        if (entries.size() > ItemRewardData.MAX_ITEMS) {
            throw new IllegalArgumentException("Too many items in reward");
        }

        List<ItemStack> items = new ArrayList<>();

        for (int i = 0; i < entries.size(); i++) {
            try {
                items.add(ItemStackDeserializer.deserialize(entries.get(i)));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid reward item at index " + i + ": " + e.getMessage(), e);
            }
        }

        return new ItemRewardData(items);
    }
}