package com.github.spacemex.customplugin.api.jobs.reward;

import org.bukkit.NamespacedKey;

import java.math.BigDecimal;

public final class JobRewards {

    private JobRewards() {}

    public static final JobRewardType<BigDecimal> MONEY;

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

    static {
        MONEY = new JobRewardType<>(new NamespacedKey("customplugin", "money"), BigDecimal.class);
    }
}
