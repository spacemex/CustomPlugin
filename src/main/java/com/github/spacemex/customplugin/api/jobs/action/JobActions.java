package com.github.spacemex.customplugin.api.jobs.action;

import com.github.spacemex.customplugin.api.jobs.event.JobBiomeVisitEvent;
import com.github.spacemex.customplugin.api.jobs.event.JobStationResultEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.*;

import java.util.Objects;

public final class JobActions {

    private JobActions() {
    }

    public static final JobActionType<BlockBreakEvent> BLOCK_BREAK;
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
    public static final JobActionType<BlockFertilizeEvent> BLOCK_FERTILIZE;
    public static final JobActionType<PlayerBucketFillEvent> BUCKET_FILL;
    public static final JobActionType<PlayerBucketEmptyEvent> BUCKET_EMPTY;
    public static final JobActionType<PlayerItemBreakEvent> ITEM_BREAK;
    public static final JobActionType<EntityDamageByEntityEvent> ENTITY_DAMAGE;
    public static final JobActionType<PlayerAdvancementDoneEvent> ADVANCEMENT_COMPLETE;
    public static final JobActionType<PlayerChangedWorldEvent> WORLD_CHANGE;
    public static final JobActionType<JobStationResultEvent> SMITH_ITEM;
    public static final JobActionType<JobStationResultEvent> ANVIL_USE;
    public static final JobActionType<JobStationResultEvent> VILLAGER_TRADE;
    public static final JobActionType<JobStationResultEvent> CRAFT_TAKE;
    public static final JobActionType<JobBiomeVisitEvent> BIOME_ENTER;
    public static final JobActionType<JobBiomeVisitEvent> BIOME_DISCOVER;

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
        BLOCK_FERTILIZE = create("block_fertilize", BlockFertilizeEvent.class);
        BUCKET_FILL = create("bucket_fill", PlayerBucketFillEvent.class);
        BUCKET_EMPTY = create("bucket_empty", PlayerBucketEmptyEvent.class);
        ITEM_BREAK = create("item_break", PlayerItemBreakEvent.class);
        ENTITY_DAMAGE = create("entity_damage", EntityDamageByEntityEvent.class);
        ADVANCEMENT_COMPLETE = create("advancement_complete", PlayerAdvancementDoneEvent.class);
        WORLD_CHANGE = create("world_change", PlayerChangedWorldEvent.class);
        SMITH_ITEM = create("smith_item", JobStationResultEvent.class);
        ANVIL_USE = create("anvil_use", JobStationResultEvent.class);
        VILLAGER_TRADE = create("villager_trade", JobStationResultEvent.class);
        CRAFT_TAKE = create("craft_take", JobStationResultEvent.class);
        BIOME_ENTER = create("biome_enter", JobBiomeVisitEvent.class);
        BIOME_DISCOVER = create("biome_discover", JobBiomeVisitEvent.class);
    }
}
