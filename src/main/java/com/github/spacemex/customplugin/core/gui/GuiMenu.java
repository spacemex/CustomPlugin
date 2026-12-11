package com.github.spacemex.customplugin.core.gui;

import org.bukkit.entity.Player;

public interface GuiMenu {

    String getTitle();

    int getSize();

    void render(GuiSession session, Player player);

    default boolean shouldAutoRefresh() {
        return false;
    }
}
