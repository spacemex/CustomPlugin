package com.github.spacemex.customplugin.feature.jobs.runtime;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class JobRewardPolicy {

    private static final String ROOT = "jobs.rewards.";

    private final Plugin plugin;

    public JobRewardPolicy(Plugin plugin) {
        this.plugin = plugin;
    }

    public Settings resolve(Player player, NamespacedKey jobId, NamespacedKey actionId) {
        var config = plugin.getConfig();

        BigDecimal xpMultiplier = decimal(config.get(ROOT + "experience-multiplier"), BigDecimal.ONE);
        BigDecimal moneyMultiplier = decimal(config.get(ROOT + "economy.multiplier"), BigDecimal.ONE);
        BigDecimal moneyPerXp = decimal(config.get(ROOT + "economy.money-per-xp"), new BigDecimal("0.10"));
        BigDecimal levelUpBonus = decimal(config.get(ROOT + "economy.level-up-bonus"), new BigDecimal("5.00"));

        for (var entry : config.getMapList(ROOT + "overrides")) {
            Object job = entry.get("job");
            Object action = entry.get("action");

            if (job != null && !jobId.toString().equals(job)) continue;

            if (action != null && !actionId.toString().equals(action)) continue;

            xpMultiplier = decimal(entry.get("experience-multiplier"), xpMultiplier);
            moneyMultiplier = decimal(entry.get("money-multiplier"), moneyMultiplier);
            moneyPerXp = decimal(entry.get("money-per-xp"), moneyPerXp);
            levelUpBonus = decimal(entry.get("level-up-bonus"), levelUpBonus);
        }

        BigDecimal permissionXp = BigDecimal.ONE;
        BigDecimal permissionMoney = BigDecimal.ONE;

        for (var entry : config.getMapList(ROOT + "permission-bonuses")) {
            if (!(entry.get("permission") instanceof String permission) || permission.isBlank() || !player.hasPermission(permission))
                continue;


            permissionXp = permissionXp.max(decimal(entry.get("experience-multiplier"), BigDecimal.ONE));
            permissionMoney = permissionMoney.max(decimal(entry.get("money-multiplier"), BigDecimal.ONE));
        }

        return new Settings(xpMultiplier.multiply(permissionXp), moneyMultiplier.multiply(permissionMoney), moneyPerXp, levelUpBonus);
    }

    private static BigDecimal decimal(Object value, BigDecimal fallback) {
        if (value == null) {
            return fallback;
        }

        BigDecimal result = new BigDecimal(value.toString());

        if (result.signum() < 0) {
            throw new IllegalArgumentException("Reward configuration cannot be negative: " + value);
        }

        return result;
    }

    public record Settings(BigDecimal xpMultiplier, BigDecimal moneyMultiplier, BigDecimal moneyPerXp,
                    BigDecimal levelUpBonus) {
        public long calculateExperience(long baseExperience) {
            return BigDecimal.valueOf(baseExperience).multiply(xpMultiplier).setScale(0, RoundingMode.DOWN).longValueExact();
        }

        public BigDecimal calculateLegacyMoney(long baseExperience) {
            return moneyPerXp.multiply(BigDecimal.valueOf(baseExperience));
        }

        public BigDecimal calculateMoney(BigDecimal baseMoney, int levelsGained) {
            return baseMoney.add(levelUpBonus.multiply(BigDecimal.valueOf(levelsGained))).multiply(moneyMultiplier);
        }
    }
}