package com.github.spacemex.customplugin.api.jobs.action;

import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;

import java.util.Objects;

public final class JobActions {

    private JobActions() {}

    public static final  JobActionType<BlockBreakEvent> BLOCK_BREAK;
    public static final JobActionType<BlockPlaceEvent> BLOCK_PLACE;
    public static final JobActionType<EntityDeathEvent> ENTITY_KILL;
    public static final JobActionType<PlayerFishEvent> FISH_CATCH;
    public static final JobActionType<EntityBreedEvent> ENTITY_BREED;
    public static final JobActionType<EntityTameEvent> ENTITY_TAME;
    public static final JobActionType<PlayerShearEntityEvent> ENTITY_SHEAR;
    public static final JobActionType<PlayerHarvestBlockEvent> BLOCK_HARVEST;
    public static final JobActionType<FurnaceExtractEvent> FURNACE_EXTRACT;
    public static final JobActionType<EnchantItemEvent> ITEM_ENCHANT;
    public static final JobActionType<CraftItemEvent> ITEM_CRAFT;
    public static final JobActionType<PlayerItemConsumeEvent> ENTITY_CONSUME;

    private static <E extends Event> JobActionType<E> create(String path, Class<E> eventType) {
        NamespacedKey id = Objects.requireNonNull(NamespacedKey.fromString("customplugin:" + path));
        return new JobActionType<>(id, eventType);
    }

    static {
        BLOCK_BREAK = create("block_break", BlockBreakEvent.class);
        BLOCK_PLACE = create("block_place", BlockPlaceEvent.class);
        ENTITY_KILL = create("entity_kill", EntityDeathEvent.class);
        FISH_CATCH = create("fish_catch", PlayerFishEvent.class);
        ENTITY_BREED = create("entity_breed", EntityBreedEvent.class);
        ENTITY_TAME = create("entity_tame", EntityTameEvent.class);
        ENTITY_SHEAR = create("entity_shear", PlayerShearEntityEvent.class);
        BLOCK_HARVEST = create("block_harvest", PlayerHarvestBlockEvent.class);
        FURNACE_EXTRACT = create("furnace_extract", FurnaceExtractEvent.class);
        ITEM_ENCHANT = create("item_enchant", EnchantItemEvent.class);
        ITEM_CRAFT = create("item_craft", CraftItemEvent.class);
        ENTITY_CONSUME = create("entity_consume", PlayerItemConsumeEvent.class);
    }
}
