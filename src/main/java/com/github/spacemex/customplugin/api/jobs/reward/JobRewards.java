package com.github.spacemex.customplugin.api.jobs.reward;

import com.github.spacemex.customplugin.api.jobs.reward.data.ItemRewardData;
import com.github.spacemex.customplugin.api.jobs.reward.data.PermissionRewardData;
import com.github.spacemex.customplugin.api.jobs.reward.data.TextRewardData;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.List;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class JobRewards {

    private JobRewards() {}

    public static final JobRewardType<BigDecimal> MONEY;
    public static final JobRewardType<ItemRewardData> ITEMS;
    public static final JobRewardType<TextRewardData> COMMANDS;
    public static final JobRewardType<TextRewardData> MESSAGES;
    public static final JobRewardType<PermissionRewardData> PERMISSIONS;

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

    public static JobReward<TextRewardData> commands(String... commands) {
        return commands(List.of(commands));
    }

    public static JobReward<TextRewardData> commands(List<String> commands) {
        return JobReward.of(COMMANDS, TextRewardData.commands(commands));
    }

    public static JobReward<TextRewardData> messages(String... messages) {
        return messages(List.of(messages));
    }

    public static JobReward<TextRewardData> messages(List<String> messages) {
        return JobReward.of(MESSAGES, new TextRewardData(messages));
    }

    public static JobReward<PermissionRewardData> permissions(String... permissions) {
        return permissions(List.of(permissions));
    }

    public static JobReward<PermissionRewardData> permissions(List<String> permissions) {
        return JobReward.of(PERMISSIONS, new PermissionRewardData(permissions));
    }

    static {
        MONEY = new JobRewardType<>(new NamespacedKey(PLUGIN_ID, "money"), BigDecimal.class);
        ITEMS = new JobRewardType<>(new NamespacedKey(PLUGIN_ID, "items"), ItemRewardData.class);
        COMMANDS = new JobRewardType<>(new NamespacedKey(PLUGIN_ID, "commands"), TextRewardData.class);
        MESSAGES = new JobRewardType<>(new NamespacedKey(PLUGIN_ID, "messages"), TextRewardData.class);
        PERMISSIONS = new JobRewardType<>(new NamespacedKey(PLUGIN_ID, "permissions"), PermissionRewardData.class);
    }
}
