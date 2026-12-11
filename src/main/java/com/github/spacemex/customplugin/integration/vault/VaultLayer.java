package com.github.spacemex.customplugin.integration.vault;

import net.milkbowl.vault.chat.Chat;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;

public record VaultLayer(EconomyHook economyHook, PermissionHook permissionHook, ChatHook chatHook) {

    public Economy getEconomy() {
        return economyHook.getEconomy();
    }

    public Permission getPermissions() {
        return permissionHook.getPermission();
    }

    public Chat getChat() {
        return chatHook.getChat();
    }
}
