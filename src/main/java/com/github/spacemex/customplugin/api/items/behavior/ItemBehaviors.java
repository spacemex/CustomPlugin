package com.github.spacemex.customplugin.api.items.behavior;

import com.github.spacemex.customplugin.api.items.behavior.data.FeedBehaviorData;
import com.github.spacemex.customplugin.api.items.behavior.data.ParticleBehaviorData;
import com.github.spacemex.customplugin.api.items.behavior.data.SoundBehaviorData;
import org.bukkit.NamespacedKey;
import org.bukkit.potion.PotionEffect;

import java.util.EnumSet;
import java.util.Set;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class ItemBehaviors {

    private ItemBehaviors() {
    }

    public static final ItemBehaviorType<String> MESSAGE;
    public static final ItemBehaviorType<Double> HEAL;
    public static final ItemBehaviorType<SoundBehaviorData> SOUND;
    public static final ItemBehaviorType<ParticleBehaviorData> PARTICLE;
    public static final ItemBehaviorType<FeedBehaviorData> FEED;
    public static final ItemBehaviorType<PotionEffect> POTION_EFFECT;
    public static final ItemBehaviorType<Integer> GIVE_EXPERIENCE;
    public static final ItemBehaviorType<String> COMMAND;
    public static final ItemBehaviorType<Double> DAMAGE;

    public static ItemBehavior<String> message(ItemTrigger trigger, String text) {
        return ItemBehavior.of(MESSAGE, trigger, text);
    }

    public static ItemBehavior<Double> heal(ItemTrigger trigger, double amount) {
        return ItemBehavior.of(HEAL, trigger, amount);
    }

    public static ItemBehavior<SoundBehaviorData> sound(ItemTrigger trigger, SoundBehaviorData data) {
        return ItemBehavior.of(SOUND, trigger, data);
    }

    public static ItemBehavior<ParticleBehaviorData> particle(ItemTrigger trigger, ParticleBehaviorData data) {
        return ItemBehavior.of(PARTICLE, trigger, data);
    }

    public static ItemBehavior<FeedBehaviorData> feed(ItemTrigger trigger, FeedBehaviorData data) {
        return ItemBehavior.of(FEED, trigger, data);
    }

    public static ItemBehavior<PotionEffect> potionEffect(ItemTrigger trigger, PotionEffect effect) {
        return ItemBehavior.of(POTION_EFFECT, trigger, effect);
    }

    public static ItemBehavior<Integer> giveExperience(ItemTrigger trigger, int amount) {
        return ItemBehavior.of(GIVE_EXPERIENCE, trigger, amount);
    }

    public static ItemBehavior<String> command(ItemTrigger trigger, String command) {
        return ItemBehavior.of(COMMAND, trigger, command);
    }

    @SuppressWarnings("all")
    private static <T> ItemBehaviorType<T> register(String id, Class<T> value, Set<ItemTrigger> triggers, boolean requiresAbility) {
        return new ItemBehaviorType<T>(new NamespacedKey(PLUGIN_ID, id), value, triggers, requiresAbility);
    }

    private static <T> ItemBehaviorType<T> register(String id, Class<T> value, Set<ItemTrigger> triggers) {
        return register(id, value, triggers, false);
    }

    public static ItemBehavior<Double> damage(ItemTrigger trigger, double amount) {
        return ItemBehavior.of(DAMAGE, trigger, amount);
    }

    static {
        Set<ItemTrigger> clickTriggers = Set.of(ItemTrigger.RIGHT_CLICK, ItemTrigger.LEFT_CLICK);
        Set<ItemTrigger> abilityTriggers = EnumSet.allOf(ItemTrigger.class);

        abilityTriggers.removeIf(trigger -> !trigger.supportsAbility());

        Set<ItemTrigger> rewardTriggers = Set.of(ItemTrigger.RIGHT_CLICK, ItemTrigger.LEFT_CLICK, ItemTrigger.ENTITY_KILL);

        MESSAGE = register("message", String.class, EnumSet.allOf(ItemTrigger.class));
        HEAL = register("heal", Double.class, abilityTriggers, true);
        SOUND = register("sound", SoundBehaviorData.class, EnumSet.allOf(ItemTrigger.class));
        PARTICLE = register("particle", ParticleBehaviorData.class, EnumSet.allOf(ItemTrigger.class));
        FEED = register("feed", FeedBehaviorData.class, clickTriggers, true);
        POTION_EFFECT = register("potion_effect", PotionEffect.class, abilityTriggers, true);
        GIVE_EXPERIENCE = register("give_experience", Integer.class, rewardTriggers, true);
        COMMAND = register("command", String.class, rewardTriggers, true);
        DAMAGE = register("damage", Double.class, Set.of(ItemTrigger.ENTITY_DAMAGE, ItemTrigger.PROJECTILE_DAMAGE), true);
    }
}