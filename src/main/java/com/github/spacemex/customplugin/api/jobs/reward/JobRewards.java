package com.github.spacemex.customplugin.api.jobs.reward;

import com.github.spacemex.customplugin.api.jobs.reward.data.ItemRewardData;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.List;

public final class JobRewards {

    private JobRewards() {}

    public static final JobRewardType<BigDecimal> MONEY;
    public static final JobRewardType<ItemRewardData> ITEMS;

    public static JobReward<BigDecimal> money(String amount) {
        return money(new BigDecimal(amount));
    }

    public static JobReward<BigDecimal> money(double amount) {
        return money(BigDecimal.valueOf(amount));
    }

    public static JobReward<BigDecimal> money(BigDecimal amount) {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Money reward cannot be negative");
        }

        return JobReward.of(MONEY, amount);
    }

    public static JobReward<ItemRewardData> items(ItemStack... items) {
        return items(List.of(items));
    }

    public static JobReward<ItemRewardData> items(List<ItemStack> items) {
        return JobReward.of(ITEMS, new ItemRewardData(items));
    }

    static {
        MONEY = new JobRewardType<>(new NamespacedKey("customplugin", "money"), BigDecimal.class);
        ITEMS = new JobRewardType<>(new NamespacedKey("customplugin", "items"), ItemRewardData.class);
    }
}
