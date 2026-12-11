package com.github.spacemex.customplugin.core.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class GuiManager implements Listener {

    private final Plugin plugin;

    private final Map<UUID, GuiSession> sessions = new HashMap<>();

    private final BukkitTask refreshTask;

    public GuiManager(Plugin plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        this.refreshTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::refreshAll, 20L, 20L);
    }

    public void open(Player player, GuiMenu menu) {
        requireMainThread();
        GuiSession session = new GuiSession(player, menu);

        session.render(player);
        player.openInventory(session.getInventory());

        if (isViewing(player, session)) {
            sessions.put(player.getUniqueId(), session);
        }
    }

    public void close(Player player) {
        requireMainThread();
        GuiSession session = sessions.get(player.getUniqueId());

        if (session != null && isViewing(player, session)) {
            player.closeInventory();
        }
    }

    public boolean hasOpenMenu(Player player) {
        GuiSession session = sessions.get(player.getUniqueId());
        return session != null && isViewing(player, session);
    }

    public void refresh(Player player) {
        requireMainThread();
        GuiSession session = sessions.get(player.getUniqueId());

        if (session == null || !isViewing(player, session) || session.isClickPending()) {
            return;
        }

        renderSafely(player, session);
    }

    private void refreshAll() {
        for (GuiSession session : List.copyOf(sessions.values())) {
            Player player = Bukkit.getPlayer(session.getPlayerId());

            if (player == null || !isViewing(player, session)) {
                sessions.remove(session.getPlayerId(), session);
                continue;
            }

            if (!session.getMenu().shouldAutoRefresh() || session.isClickPending()) {
                continue;
            }

            renderSafely(player, session);
        }
    }

    private void renderSafely(Player player, GuiSession session) {
        try {
            session.render(player);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to render GUI: " + session.getMenu().getTitle(), e);
            if (isViewing(player, session)) {
                player.closeInventory();
            }
        }
    }

    private boolean isViewing(Player player, GuiSession session) {
        return player.getOpenInventory().getTopInventory().getHolder() == session;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof GuiSession session)) {
            return;
        }

        boolean previouslyCancelled = event.isCancelled();

        event.setCancelled(true);

        if (previouslyCancelled) return;

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (sessions.get(player.getUniqueId()) != session) {
            return;
        }

        int slot = event.getRawSlot();

        if (slot < 0 || slot >= session.getSize()) {
            return;
        }

        if (event.getClick() != ClickType.LEFT) {
            return;
        }

        if (session.isClickPending()) {
            return;
        }

        var button = session.getButton(slot);

        if (button == null) return;

        session.setClickPending(true);

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            try {
                if (!player.isOnline() || sessions.get(player.getUniqueId()) != session || !isViewing(player, session)) {
                    return;
                }

                button.accept(player);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to execute GUI button", e);
            } finally {
                session.setClickPending(false);
                if (player.isOnline() && sessions.get(player.getUniqueId()) == session && isViewing(player, session)) {
                    renderSafely(player, session);
                }
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof GuiSession) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof GuiSession session) {
            sessions.remove(event.getPlayer().getUniqueId(), session);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        requireMainThread();
        refreshTask.cancel();

        for (GuiSession session : List.copyOf(sessions.values())) {
            Player player = Bukkit.getPlayer(session.getPlayerId());

            if (player != null && isViewing(player, session)) {
                player.closeInventory();
            }
        }

        sessions.clear();

        HandlerList.unregisterAll(this);
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("GUIs must be managed on the server thread");
        }
    }
}