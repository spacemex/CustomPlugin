package com.github.spacemex.customplugin.api.items.behavior;

public enum ItemTrigger {
    RIGHT_CLICK,
    LEFT_CLICK,
    BLOCK_BREAK,
    BLOCK_PLACE,
    ENTITY_DAMAGE,
    ENTITY_KILL,
    DAMAGE_TAKEN,
    PROJECTILE_HIT,
    PROJECTILE_DAMAGE,
    CONSUME,
    ITEM_DROP,
    HELD_TICK,
    EQUIPPED_TICK;

    public boolean isClick() {
        return this == RIGHT_CLICK || this == LEFT_CLICK;
    }

    public boolean supportsAbility() {
        return switch (this) {
            case RIGHT_CLICK, LEFT_CLICK,
                 ENTITY_DAMAGE, ENTITY_KILL, DAMAGE_TAKEN,
                 PROJECTILE_HIT, PROJECTILE_DAMAGE,
                 HELD_TICK, EQUIPPED_TICK -> true;
            default -> false;
        };
    }

    public boolean requiresEquippedItem() {
        return this == DAMAGE_TAKEN || this == HELD_TICK || this == EQUIPPED_TICK;
    }
}