package com.github.spacemex.customplugin.feature.jobs.reward;

import com.github.spacemex.customplugin.api.jobs.reward.JobRewardContext;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardHandler;
import com.github.spacemex.customplugin.api.jobs.reward.data.TextRewardData;
import com.github.spacemex.customplugin.integration.placeholder_api.PapiIntegration;
import org.bukkit.ChatColor;

public final class MessageReward implements JobRewardHandler<TextRewardData> {

    private final PapiIntegration papi;

    public MessageReward(PapiIntegration papi) {
        this.papi = papi;
    }

    @Override
    public void grant(JobRewardContext context, TextRewardData value) {
        for (String template : value.lines()) {
            String message = RewardPlaceholders.resolve(context, template);

            if (papi != null && papi.isAvailable()) {
                message = papi.setPlaceholders(context.player(), message);
            }

            message = ChatColor.translateAlternateColorCodes('&', message);

            context.player().sendMessage(message);
        }
    }
}