package com.github.spacemex.customplugin.feature.jobs.reward;

import java.math.BigDecimal;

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
}