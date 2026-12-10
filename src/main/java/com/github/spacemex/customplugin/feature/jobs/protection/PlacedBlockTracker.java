package com.github.spacemex.customplugin.feature.jobs.protection;

import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.FallingBlock;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

public final class PlacedBlockTracker implements Listener {

    private final Plugin plugin;
    private final NamespacedKey fallingBlockKey;

    public PlacedBlockTracker(Plugin plugin) {
        this.plugin = plugin;
        this.fallingBlockKey = new NamespacedKey(plugin, "jobs/falling_block");
    }

    private NamespacedKey getBlockKey(Block block) {
        return new NamespacedKey(plugin, "jobs/placed/"
                + (block.getX() & 15) + "/"
                + block.getY() + "/"
                + (block.getZ() & 15)
        );
    }

    public boolean isPlayerPlaced(Block block) {
        return block.getChunk().getPersistentDataContainer().has(getBlockKey(block), PersistentDataType.BYTE);
    }

    public void markPlaced(Block block) {
        block.getChunk().getPersistentDataContainer().set(getBlockKey(block), PersistentDataType.BYTE, (byte) 1);
    }

    public void clear(Block block) {
        block.getChunk().getPersistentDataContainer().remove(getBlockKey(block));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!event.canBuild()) return;

        if (event instanceof BlockMultiPlaceEvent multi) {
            multi.getReplacedBlockStates().forEach(state -> markPlaced(state.getBlock()));
            return;
        }

        markPlaced(event.getBlockPlaced());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().forEach(this::clear);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().forEach(this::clear);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent event) {
        clear(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLeavesDecay(LeavesDecayEvent event) {
        clear(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        moveBlocks(event.getBlocks(), event.getDirection());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlock().getBlockData() instanceof Directional directional) {
            moveBlocks(event.getBlocks(), directional.getFacing().getOppositeFace());
        }
    }

    private void moveBlocks(List<Block> blocks, BlockFace direction) {
        List<BlockMovement> movements = new ArrayList<>();

        for (Block block : blocks) {
            movements.add(new BlockMovement(block, block.getRelative(direction), isPlayerPlaced(block)));
        }

        for (BlockMovement movement : movements) {
            clear(movement.source());
        }

        for (BlockMovement movement : movements) {
            if (movement.playerPlaced()) {
                markPlaced(movement.destination());
            } else {
                clear(movement.destination());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFallingBlock(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof FallingBlock falling)) {
            return;
        }

        Block block = event.getBlock();
        var data = falling.getPersistentDataContainer();

        if (event.getTo() != falling.getBlockData().getMaterial()) {
            if (isPlayerPlaced(block)) {
                data.set(fallingBlockKey, PersistentDataType.BYTE, (byte) 1);
            }

            clear(block);
        } else {
            if (data.has(fallingBlockKey, PersistentDataType.BYTE)) {
                markPlaced(block);
            } else {
                clear(block);
            }
        }
    }

    private record BlockMovement(Block source, Block destination, boolean playerPlaced) {}
}
