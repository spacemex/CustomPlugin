package com.github.spacemex.customplugin.feature.jobs.reward;

import com.github.spacemex.customplugin.api.jobs.reward.JobRewardContext;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardHandler;
import com.github.spacemex.customplugin.api.jobs.reward.data.ItemRewardData;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ItemReward implements JobRewardHandler<ItemRewardData> {

    @Override
    public void grant(JobRewardContext context, ItemRewardData value) {
        Player player = context.player();
        var inventory = player.getInventory();
        ItemStack[] items = value.items().toArray(ItemStack[]::new);

        var leftovers = inventory.addItem(items);

        if (leftovers.isEmpty()) {
            return;
        }

        for (ItemStack item : leftovers.values()) {
            if (item.getAmount() <= 0) {
                continue;
            }

            player.getWorld().dropItem(player.getLocation(), item, dropped -> {
                dropped.setOwner(player.getUniqueId());
                dropped.setPickupDelay(20);
            });
        }

        player.sendMessage(ChatColor.YELLOW + "Your inventory is full. " + "Excess job rewards were dropped nearby.");
    }
}