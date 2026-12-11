package com.github.spacemex.customplugin.integration.vault;

import net.milkbowl.vault.permission.Permission;
import org.bukkit.plugin.Plugin;

public final class PermissionHook {

    private final Plugin plugin;

    public PermissionHook(Plugin plugin) {
        this.plugin = plugin;
    }

    public Permission getPermission() {
        return plugin.getServer().getServicesManager().load(Permission.class);
    }

    public boolean isAvailable() {
        return getPermission() != null;
    }
}
