package com.github.spacemex.customplugin.feature.jobs.reward;

import com.github.spacemex.customplugin.CustomPlugin;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardContext;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardHandler;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class VaultMoneyReward implements JobRewardHandler<BigDecimal> {

    private final CustomPlugin plugin;

    public VaultMoneyReward(CustomPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void grant(JobRewardContext context, BigDecimal value) {
        if (!plugin.getConfig().getBoolean("jobs.rewards.economy.enabled", false)) return;

        if (value.signum() <= 0) {
            return;
        }

        var hook = plugin.getVault().economyHook();

        if (hook == null) {
            return;
        }

        var economy = hook.getEconomy();

        if (economy == null) {
            return;
        }

        int fractionalDigits = economy.fractionalDigits();

        if (fractionalDigits >= 0) {
            value = value.setScale(fractionalDigits, RoundingMode.DOWN);
        }

        double amount = value.doubleValue();

        if (!Double.isFinite(amount) || amount <= 0) {
            return;
        }

        var response = economy.depositPlayer(context.player(), amount);

        if (!response.transactionSuccess()) {
            plugin.getLogger().warning("Failed to deposit job reward for " + context.player().getName() + ": " + response.errorMessage);
        }
    }
}