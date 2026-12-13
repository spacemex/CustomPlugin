package com.github.spacemex.customplugin.feature.jobs.reward;

import com.github.spacemex.customplugin.api.jobs.reward.JobRewardContext;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardHandler;
import com.github.spacemex.customplugin.api.jobs.reward.data.TextRewardData;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.logging.Level;

public final class CommandReward implements JobRewardHandler<TextRewardData> {

    private final Plugin plugin;
    private boolean executing;

    public CommandReward(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin);
    }

    @Override
    public void grant(JobRewardContext context, TextRewardData value) {
        if (executing) {
            return;
        }

        TextRewardData commands = TextRewardData.commands(value.lines());

        executing = true;

        try {
            for (String template : commands.lines()) {
                try {
                    String command = RewardPlaceholders.resolveCommand(context, template);
                    boolean dispatched = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);

                    if (!dispatched) {
                        plugin.getLogger().warning(
                                "Failed to dispatch command reward for job " + context.job().id());
                    }

                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Command reward failed for job " + context.job().id(), e);
                }
            }
        } finally {
            executing = false;
        }
    }
}