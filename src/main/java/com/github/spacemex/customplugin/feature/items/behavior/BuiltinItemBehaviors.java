package com.github.spacemex.customplugin.feature.items.behavior;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorRegistry;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviors;
import com.github.spacemex.customplugin.integration.placeholder_api.PapiIntegration;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.ChatColor;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.Set;

public final class BuiltinItemBehaviors {

    private BuiltinItemBehaviors() {
    }

    public static void register(Plugin plugin, PapiIntegration papiIntegration, ItemBehaviorRegistry registry) {
        registry.register(plugin, ItemBehaviors.MESSAGE, BuiltinItemBehaviors::deserializeMessage, BuiltinItemBehaviors::validateMessage,
                (context, text) -> {
                    String message = text;

                    if (papiIntegration != null && papiIntegration.isAvailable()) {
                        message = PlaceholderAPI.setPlaceholders(context.player(), message);
                    }

                    context.player().sendMessage(ChatColor.translateAlternateColorCodes('&', message));
                });
    }

    private static String deserializeMessage(Map<String, Object> parameters) {
        if (!parameters.keySet().equals(Set.of("text"))) {
            throw new IllegalArgumentException("Message behavior requires only the text property");
        }

        if (!(parameters.get("text") instanceof String text)) {
            throw new IllegalArgumentException("Expected message text");
        }

        return text;
    }

    private static void validateMessage(String text) {
        if (text.isBlank() || text.length() > 1024) {
            throw new IllegalArgumentException("Message must contain 1 to 1024 characters");
        }

        if (text.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Message contains control characters");
        }
    }
}