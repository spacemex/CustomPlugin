package com.github.spacemex.customplugin.api.items.ability;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehavior;
import com.github.spacemex.customplugin.api.items.behavior.ItemTrigger;

import java.util.List;
import java.util.Objects;

public record ItemAbility(String id, ItemTrigger trigger, int cooldownSeconds, int consumeItem,
                          AbilityConditions conditions, List<ItemBehavior<?>> behaviors) {

    public ItemAbility {
        Objects.requireNonNull(id);
        Objects.requireNonNull(trigger);
        Objects.requireNonNull(conditions);

        if (!id.matches("[a-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("Invalid ability identifier: " + id);
        }

        if (!trigger.supportsAbility()) {
            throw new IllegalArgumentException("Unsupported ability trigger: " + trigger);
        }

        if (!trigger.isClick() && consumeItem != 0) {
            throw new IllegalArgumentException("Only click abilities support item consumption");
        }
        if (cooldownSeconds < 0 || cooldownSeconds > 86_400) {
            throw new IllegalArgumentException("Cooldown must be between 0 and 86400 seconds");
        }

        if (consumeItem < 0 || consumeItem > 99) {
            throw new IllegalArgumentException("Invalid ability item consumption amount");
        }

        behaviors = List.copyOf(behaviors);

        if (behaviors.isEmpty() || behaviors.size() > 16) {
            throw new IllegalArgumentException("An ability must contain 1 to 16 behaviors");
        }

        for (var behavior : behaviors) {
            if (behavior.trigger() != trigger) {
                throw new IllegalArgumentException("Behavior trigger must match ability trigger");
            }
        }
    }
}