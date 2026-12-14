package com.github.spacemex.customplugin.feature.items.behavior;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorRegistry;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviors;
import com.github.spacemex.customplugin.api.items.behavior.data.ParticleBehaviorData;
import com.github.spacemex.customplugin.api.items.behavior.data.SoundBehaviorData;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.plugin.Plugin;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class BuiltinAbilityBehaviors {

    private BuiltinAbilityBehaviors() {
    }

    public static void register(Plugin plugin, ItemBehaviorRegistry registry) {
        registry.register(plugin, ItemBehaviors.HEAL, BuiltinAbilityBehaviors::deserializeHeal, BuiltinAbilityBehaviors::validateHeal,
                BuiltinAbilityBehaviors::heal);

        registry.register(plugin, ItemBehaviors.SOUND, BuiltinAbilityBehaviors::deserializeSound, value -> {
                },
                (context, value) -> {
                    var player = context.player();
                    player.playSound(player.getLocation(), value.sound().toString(), value.volume(), value.pitch());
                });

        registry.register(plugin, ItemBehaviors.PARTICLE, BuiltinAbilityBehaviors::deserializeParticle, value -> {
        }, (context, value) -> {
            var player = context.player();
            player.getWorld().spawnParticle(value.particle(), player.getLocation().add(0, 1, 0),
                    value.count(), 0.35, 0.5, 0.35, 0.0);
        });
    }

    private static double deserializeHeal(Map<String, Object> parameters) {
        validateFields(parameters, Set.of("amount"));
        return decimal(parameters.get("amount")).doubleValue();
    }

    private static void validateHeal(double amount) {
        if (!Double.isFinite(amount) || amount <= 0.0 || amount > 1024.0) {
            throw new IllegalArgumentException("Invalid healing amount");
        }
    }

    private static void heal(ItemBehaviorContext context, double amount) {
        if (!context.isAbility()) {
            return;
        }

        var player = context.player();
        var attribute = player.getAttribute(Attribute.MAX_HEALTH);

        if (attribute == null || player.isDead()) {
            return;
        }

        double missing = attribute.getValue() - player.getHealth();
        double requested = Math.min(missing, amount);

        if (requested <= 0.0) {
            return;
        }

        var event = new EntityRegainHealthEvent(player, requested, EntityRegainHealthEvent.RegainReason.MAGIC);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled() || !player.isOnline() || player.isDead()
                || !Double.isFinite(event.getAmount()) || event.getAmount() <= 0.0) {
            return;
        }

        attribute = player.getAttribute(Attribute.MAX_HEALTH);

        if (attribute == null) {
            return;
        }

        player.setHealth(Math.min(attribute.getValue(), player.getHealth() + event.getAmount()));
    }

    private static SoundBehaviorData deserializeSound(Map<String, Object> parameters) {
        validateFields(parameters, Set.of("sound", "volume", "pitch"));

        NamespacedKey sound = NamespacedKey.fromString(requireString(parameters.get("sound")));

        if (sound == null) {
            throw new IllegalArgumentException("Invalid sound identifier");
        }

        return new SoundBehaviorData(sound, decimal(parameters.getOrDefault("volume", 1.0)).floatValue(),
                decimal(parameters.getOrDefault("pitch", 1.0)).floatValue());
    }

    private static ParticleBehaviorData deserializeParticle(Map<String, Object> parameters) {
        validateFields(parameters, Set.of("particle", "count"));

        Particle particle = Particle.valueOf(requireString(parameters.get("particle")).toUpperCase(Locale.ROOT));
        int count = decimal(parameters.getOrDefault("count", 10)).intValueExact();

        return new ParticleBehaviorData(particle, count);
    }

    private static BigDecimal decimal(Object value) {
        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Expected a numeric value: " + value);
        }

        return new BigDecimal(value.toString());
    }

    private static String requireString(Object value) {
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("Expected a non-empty string");
        }

        return text.strip();
    }

    private static void validateFields(Map<String, Object> parameters, Set<String> allowed) {
        for (String field : parameters.keySet()) {
            if (!allowed.contains(field)) {
                throw new IllegalArgumentException("Unknown behavior parameter: " + field);
            }
        }
    }
}