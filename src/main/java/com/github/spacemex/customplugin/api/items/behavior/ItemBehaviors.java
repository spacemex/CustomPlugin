package com.github.spacemex.customplugin.api.items.behavior;

import org.bukkit.NamespacedKey;

import java.util.EnumSet;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class ItemBehaviors {

    private ItemBehaviors() {
    }

    public static final ItemBehaviorType<String> MESSAGE;

    public static ItemBehavior<String> message(ItemTrigger trigger, String text) {
        return ItemBehavior.of(MESSAGE, trigger, text);
    }

    static {
        MESSAGE = new ItemBehaviorType<>(new NamespacedKey(PLUGIN_ID, "message"), String.class, EnumSet.allOf(ItemTrigger.class));
    }
}