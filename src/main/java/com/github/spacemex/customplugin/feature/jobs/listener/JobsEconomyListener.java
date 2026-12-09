package com.github.spacemex.customplugin.feature.jobs.listener;

import com.github.spacemex.customplugin.CustomPlugin;
import com.github.spacemex.customplugin.api.jobs.event.JobExperienceGainEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class JobsEconomyListener implements Listener {

    private final CustomPlugin plugin;

    public JobsEconomyListener(CustomPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onExperienceGain(JobExperienceGainEvent event) {
        var config = plugin.getConfig();

        if (!config.getBoolean("jobs.rewards.economy.enabled", false)) return;

        if (!event.isActionReward()) return;

        var hook = plugin.getEconomyHook();

        if (hook == null) return;

        var economy = hook.getEconomy();

        if (economy == null) return;

        Player player = Bukkit.getPlayer(event.getPlayerId());

        if (player == null) return;

        double moneyPerExperience = config.getDouble("jobs.rewards.economy.money-per-xp", 0.10);
        double levelUpBonus = config.getDouble("jobs.rewards.economy.level-up-bonus", 5.0);

        if (!Double.isFinite(moneyPerExperience) || !Double.isFinite(levelUpBonus) || moneyPerExperience < 0 || levelUpBonus < 0)
            return;

        var gain = event.getGain();

        BigDecimal reward = BigDecimal.valueOf(moneyPerExperience).multiply(BigDecimal.valueOf(gain.awardedExperience())
                .add(BigDecimal.valueOf(levelUpBonus).multiply(BigDecimal.valueOf(gain.getLevelsGained()))));

        int fractionDigits = economy.fractionalDigits();

        if (fractionDigits >= 0) {
            reward = reward.setScale(fractionDigits, RoundingMode.DOWN);
        }

        double amount = reward.doubleValue();

        if (!Double.isFinite(amount) || amount <= 0) return ;

        var response = economy.depositPlayer(player, amount);

        if (!response.transactionSuccess()) {
            plugin.getLogger().warning("Failed to deposit job reward for " + player.getName() + ": " + response.errorMessage);
        }
    }
}
