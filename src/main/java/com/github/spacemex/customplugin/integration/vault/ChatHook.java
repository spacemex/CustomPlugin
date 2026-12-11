package com.github.spacemex.customplugin.integration.vault;

import net.milkbowl.vault.chat.Chat;
import org.bukkit.plugin.Plugin;

public final class ChatHook {

    private final Plugin plugin;

    public ChatHook(Plugin plugin) {
        this.plugin = plugin;
    }

    public Chat getChat() {
        return plugin.getServer().getServicesManager().load(Chat.class);
    }

    public boolean isAvailable() {
        return getChat() != null;
    }
}
