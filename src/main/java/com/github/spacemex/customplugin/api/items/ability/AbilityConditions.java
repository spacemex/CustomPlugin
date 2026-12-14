package com.github.spacemex.customplugin.api.items.ability;

import com.github.spacemex.customplugin.api.items.behavior.ItemBehaviorContext;
import com.github.spacemex.customplugin.api.items.condition.ItemCondition;
import com.github.spacemex.customplugin.api.items.condition.ItemConditionRegistry;
import com.github.spacemex.customplugin.api.items.condition.ItemConditions;
import org.bukkit.NamespacedKey;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record AbilityConditions(List<ItemCondition<?>> values) {

    public AbilityConditions {
        values = List.copyOf(values);

        if (values.size() > 32) {
            throw new IllegalArgumentException("An ability cannot contain more than 32 conditions");
        }

        Set<NamespacedKey> seen = new HashSet<>();

        for (var condition : values) {
            if (!seen.add(condition.type().id())) {
                throw new IllegalArgumentException("Duplicate ability condition: " + condition.type().id());
            }
        }
    }

    public AbilityConditions(double minimumMissingHealth, String permission, Boolean sneaking) {
        this(legacyConditions(minimumMissingHealth, permission, sneaking));
    }

    private static List<ItemCondition<?>> legacyConditions(double minimumMissingHealth, String permission, Boolean sneaking) {
        List<ItemCondition<?>> conditions = new ArrayList<>();

        conditions.add(ItemCondition.of(ItemConditions.MINIMUM_MISSING_HEALTH, minimumMissingHealth));

        if (permission != null) {
            conditions.add(ItemCondition.of(ItemConditions.PERMISSION, permission));
        }

        if (sneaking != null) {
            conditions.add(ItemCondition.of(ItemConditions.SNEAKING, sneaking));
        }

        return conditions;
    }

    public static AbilityConditions empty() {
        return new AbilityConditions(List.of());
    }

    public static AbilityConditions of(ItemCondition<?>... conditions) {
        return new AbilityConditions(List.of(conditions));
    }

    public boolean matches(ItemBehaviorContext context, ItemConditionRegistry registry) {
        for (var condition : values) {
            if (!registry.test(context, condition)) {
                return false;
            }
        }

        return true;
    }
}