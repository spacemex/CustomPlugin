package com.github.spacemex.customplugin.api.items.ability;

import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

public record AbilityConditions(double minimumMissingHealth, String permission, Boolean sneaking) {

    public AbilityConditions {
        if (!Double.isFinite(minimumMissingHealth) || minimumMissingHealth < 0.0 || minimumMissingHealth > 1024.0) {
            throw new IllegalArgumentException("Invalid minimum missing health");
        }

        if (permission != null && (permission.length() > 255
                || !permission.matches("[a-z0-9_-]+(?:\\.[a-z0-9_-]+)*"))) {
            throw new IllegalArgumentException("Invalid ability permission: " + permission);
        }
    }

    public static AbilityConditions empty() {
        return new AbilityConditions(0.0, null, null);
    }

    public boolean matches(Player player) {
        if (permission != null && !player.hasPermission(permission)) {
            return false;
        }

        if (sneaking != null && player.isSneaking() != sneaking) {
            return false;
        }

        if (minimumMissingHealth > 0.0) {
            var attribute = player.getAttribute(Attribute.MAX_HEALTH);

            if (attribute == null) {
                return false;
            }

            double missing = attribute.getValue() - player.getHealth();

            if (missing < minimumMissingHealth) {
                return false;
            }
        }

        return true;
    }
}