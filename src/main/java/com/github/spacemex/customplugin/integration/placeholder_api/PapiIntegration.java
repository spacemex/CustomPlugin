package com.github.spacemex.customplugin.integration.placeholder_api;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;

public record PapiIntegration(Plugin plugin) {

    public PapiIntegration {
        Objects.requireNonNull(plugin);
    }

    public boolean isAvailable() {
        return plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    public String setPlaceholders(Player player, String text) {
        return setPlaceholders(player.getUniqueId(), text);
    }

    public String setPlaceholders(OfflinePlayer player, String text) {
        return setPlaceholders(player.getUniqueId(), text);
    }

    public String setPlaceholders(UUID playerId, String text) {
        if (!isAvailable()) {
            return text;
        }

        try {
            Player player = Bukkit.getPlayer(playerId);

            if (player == null) {
                plugin.getLogger().warning("Failed to find player " + playerId);
                return text;
            }

            return PlaceholderAPI.setPlaceholders(player, text);
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to set placeholders for player " + playerId, e.getCause());
            return "Unknown error occurred while setting placeholders";
        }
    }
}
