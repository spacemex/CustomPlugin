package com.github.spacemex.customplugin.integration.vault;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.Plugin;

public final class EconomyHook {

    private final Plugin plugin;

    public EconomyHook(Plugin plugin) {
        this.plugin = plugin;
    }

    public Economy getEconomy() {
        return plugin.getServer().getServicesManager().load(Economy.class);
    }

    public boolean isAvailable() {
        return getEconomy() != null;
    }
}
