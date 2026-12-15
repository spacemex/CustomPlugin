package com.github.spacemex.customplugin.feature.items.behavior;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorRegistry;
import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviors;
import com.github.spacemex.customplugin.api.items.behavior.data.FeedBehaviorData;
import com.github.spacemex.customplugin.api.items.behavior.data.ParticleBehaviorData;
import com.github.spacemex.customplugin.api.items.behavior.data.SoundBehaviorData;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class BuiltinAbilityBehaviors {

    private BuiltinAbilityBehaviors() {
    }

    public static void register(Plugin plugin, ItemBehaviorRegistry registry) {
        registry.register(plugin,
                ItemBehaviors.HEAL,
                BuiltinAbilityBehaviors::deserializeHeal,
                BuiltinAbilityBehaviors::validateHeal,
                BuiltinAbilityBehaviors::heal);

        registry.register(plugin,
                ItemBehaviors.SOUND,
                BuiltinAbilityBehaviors::deserializeSound,
                value -> {
                },
                (context, value) -> {
                    var player = context.player();
                    player.playSound(player.getLocation(), value.sound().toString(), value.volume(), value.pitch());
                });

        registry.register(plugin,
                ItemBehaviors.PARTICLE,
                BuiltinAbilityBehaviors::deserializeParticle,
                value -> {
                },
                (context, value) -> {
                    var player = context.player();
                    player.getWorld().spawnParticle(value.particle(), player.getLocation().add(0, 1, 0),
                            value.count(), 0.35, 0.5, 0.35, 0.0);
                });

        registry.register(plugin,
                ItemBehaviors.FEED,
                BuiltinAbilityBehaviors::deserializeFeed,
                value -> {
                },
                BuiltinAbilityBehaviors::feed);

        registry.register(plugin,
                ItemBehaviors.POTION_EFFECT,
                BuiltinAbilityBehaviors::deserializePotionEffect,
                BuiltinAbilityBehaviors::validatePotionEffect,
                (context, effect) -> context.player().addPotionEffect(effect));

        registry.register(plugin,
                ItemBehaviors.GIVE_EXPERIENCE,
                BuiltinAbilityBehaviors::deserializeExperience,
                BuiltinAbilityBehaviors::validateExperience,
                (context, amount) -> context.player().giveExp(amount));

        registry.register(plugin,
                ItemBehaviors.COMMAND,
                BuiltinAbilityBehaviors::deserializeCommand,
                BuiltinAbilityBehaviors::validateCommand,
                (context, command) -> executeCommand(plugin, context, command));

        registry.register(plugin,
                ItemBehaviors.DAMAGE,
                BuiltinAbilityBehaviors::deserializeDamage,
                BuiltinAbilityBehaviors::validateDamage,
                BuiltinAbilityBehaviors::damage);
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

    private static FeedBehaviorData deserializeFeed(Map<String, Object> parameters) {
        validateFields(parameters, Set.of("food", "saturation"));
        return new FeedBehaviorData(decimal(parameters.get("food")).intValueExact(),
                decimal(parameters.getOrDefault("saturation", 0.0)).floatValue());
    }

    private static PotionEffect deserializePotionEffect(Map<String, Object> parameters) {
        validateFields(parameters, Set.of("effect", "duration", "amplifier", "ambient", "particles", "icon"));

        NamespacedKey id = NamespacedKey.fromString(requireString(parameters.get("effect")));

        PotionEffectType effect = id == null ? null : Registry.EFFECT.get(id);

        if (effect == null) {
            throw new IllegalArgumentException("Unknown potion effect: " + parameters.get("effect"));
        }

        int seconds = decimal(parameters.get("duration")).intValueExact();
        int amplifier = decimal(parameters.getOrDefault("amplifier", 0)).intValueExact();

        if (seconds < 1 || seconds > 86_400) {
            throw new IllegalArgumentException("Potion duration must be between " + "1 and 86400 seconds");
        }

        if (amplifier < 0 || amplifier > 9) {
            throw new IllegalArgumentException("Potion amplifier must be between 0 and 9");
        }

        return new PotionEffect(effect, Math.multiplyExact(seconds, 20), amplifier,
                requireBoolean(parameters.getOrDefault("ambient", false)),
                requireBoolean(parameters.getOrDefault("particles", true)),
                requireBoolean(parameters.getOrDefault("icon", true)));
    }

    private static void validatePotionEffect(PotionEffect effect) {
        if (effect.getDuration() < 1 || effect.getDuration() > 1_728_000) {
            throw new IllegalArgumentException("Invalid potion effect duration");
        }

        if (effect.getAmplifier() < 0 || effect.getAmplifier() > 9) {
            throw new IllegalArgumentException("Invalid potion effect amplifier");
        }

        if (effect.getType().isInstant()) {
            throw new IllegalArgumentException("Instant potion effects are not supported " + "by this behavior");
        }
    }

    private static int deserializeExperience(Map<String, Object> parameters) {
        validateFields(parameters, Set.of("amount"));
        return decimal(parameters.get("amount")).intValueExact();
    }

    private static void validateExperience(int amount) {
        if (amount < 1 || amount > 100_000) {
            throw new IllegalArgumentException("Experience amount must be between 1 and 100000");
        }
    }

    private static String deserializeCommand(Map<String, Object> parameters) {
        validateFields(parameters, Set.of("command"));

        String command = requireString(parameters.get("command"));

        if (command.startsWith("/")) {
            command = command.substring(1).strip();
        }

        return command;
    }

    private static void validateCommand(String command) {
        if (command.isBlank() || command.length() > 1024 || command.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid command");
        }

        String root = command.split("\\s+", 2)[0];

        if (!root.matches("[a-zA-Z0-9_.:-]+")) {
            throw new IllegalArgumentException("Invalid command root: " + root);
        }
    }

    private static void executeCommand(Plugin plugin, ItemBehaviorContext context, String template) {
        validateCommand(template);
        var player = context.player();
        String playerName = player.getName();

        if (!playerName.matches("[a-zA-Z0-9_.-]{1,64}")) {
            throw new IllegalArgumentException("Unsafe player name for command substitution");
        }

        String command = template.replace("{player}", playerName)
                .replace("{uuid}", player.getUniqueId().toString())
                .replace("{item_id}", context.item().id().toString()).replace("{ability_id}", context.abilityId());

        validateCommand(command);

        boolean successful = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);

        if (!successful) {
            plugin.getLogger().warning("Item ability command returned false: " + command);
        }
    }

    private static void feed(ItemBehaviorContext context, FeedBehaviorData data) {
        var player = context.player();
        int previousFood = player.getFoodLevel();
        int requestedFood = Math.min(20, previousFood + data.food());

        FoodLevelChangeEvent event = new FoodLevelChangeEvent(player, requestedFood);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled() || !player.isOnline() || player.isDead()) {
            return;
        }

        int newFood = Math.max(0, Math.min(20, event.getFoodLevel()));

        if (newFood < player.getFoodLevel()) {
            return;
        }

        player.setFoodLevel(newFood);

        float saturation = Math.min(newFood, player.getSaturation() + data.saturation());

        player.setSaturation(saturation);
    }

    private static double deserializeDamage(Map<String, Object> parameters) {
        validateFields(parameters, Set.of("amount"));
        return decimal(parameters.get("amount")).doubleValue();
    }

    private static void validateDamage(double amount) {
        if (!Double.isFinite(amount) || amount <= 0.0 || amount > 1024.0) {
            throw new IllegalArgumentException("Invalid additional damage amount");
        }
    }

    private static void damage(ItemBehaviorContext context, double amount) {
        if (!context.isAbility()) {
            return;
        }

        var target = context.target().orElse(null);

        if (!(target instanceof LivingEntity living)) {
            return;
        }

        var player = context.player();

        if (!living.isValid() || living.isDead() || living.equals(player) || !living.getWorld().equals(player.getWorld())) {
            return;
        }

        living.damage(amount, player);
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

    private static boolean requireBoolean(Object value) {
        if (!(value instanceof Boolean result)) {
            throw new IllegalArgumentException("Expected a boolean: " + value);
        }

        return result;
    }

    private static void validateFields(Map<String, Object> parameters, Set<String> allowed) {
        for (String field : parameters.keySet()) {
            if (!allowed.contains(field)) {
                throw new IllegalArgumentException("Unknown behavior parameter: " + field);
            }
        }
    }
}