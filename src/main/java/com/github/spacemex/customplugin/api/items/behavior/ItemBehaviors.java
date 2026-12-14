package com.github.spacemex.customplugin.api.items.behavior;

import com.github.spacemex.customplugin.api.items.behavior.data.ParticleBehaviorData;
import com.github.spacemex.customplugin.api.items.behavior.data.SoundBehaviorData;
import org.bukkit.NamespacedKey;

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

    @SuppressWarnings("all")
    private static <T> ItemBehaviorType<T> register(String id, Class<T> value, Set<ItemTrigger> triggers, boolean requiresAbility) {
        return new ItemBehaviorType<T>(new NamespacedKey(PLUGIN_ID, id), value, triggers, requiresAbility);
    }

    private static <T> ItemBehaviorType<T> register(String id, Class<T> value, Set<ItemTrigger> triggers) {
        return register(id, value, triggers, false);
    }

    static {
        MESSAGE = register("message", String.class, EnumSet.allOf(ItemTrigger.class));
        HEAL = register("heal", Double.class, Set.of(ItemTrigger.RIGHT_CLICK, ItemTrigger.LEFT_CLICK), true);
        SOUND = register("sound", SoundBehaviorData.class, EnumSet.allOf(ItemTrigger.class));
        PARTICLE = register("particle", ParticleBehaviorData.class, EnumSet.allOf(ItemTrigger.class));
    }
}