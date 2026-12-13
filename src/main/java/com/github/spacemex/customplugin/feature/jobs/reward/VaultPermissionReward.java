package com.github.spacemex.customplugin.feature.jobs.reward;

import com.github.spacemex.customplugin.CustomPlugin;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardContext;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardHandler;
import com.github.spacemex.customplugin.api.jobs.reward.data.PermissionRewardData;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.logging.Level;

public final class VaultPermissionReward implements JobRewardHandler<PermissionRewardData> {

    private final CustomPlugin plugin;
    private boolean unavailableWarningShown;

    public VaultPermissionReward(CustomPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin);
    }

    @Override
    public void grant(JobRewardContext context, PermissionRewardData value) {
        var vault = plugin.getVault();

        if (vault == null || vault.permissionHook() == null) {
            warnUnavailable();
            return;
        }

        Permission provider = vault.permissionHook().getPermission();

        if (provider == null || !provider.isEnabled()) {
            warnUnavailable();
            return;
        }

        unavailableWarningShown = false;

        Player player = context.player();

        if (!player.isOnline()) {
            return;
        }

        for (String permission : value.permissions()) {
            try {
                if (provider.playerHas((String) null, player, permission)) {
                    continue;
                }

                boolean granted = provider.playerAdd((String) null, player, permission);

                if (!granted) {
                    plugin.getLogger().warning("Failed to grant reward permission "
                            + permission + " to " + player.getName() + " using " + provider.getName());
                }

            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to process permission reward "
                        + permission + " for " + player.getName(), e);
            }
        }
    }

    private void warnUnavailable() {
        if (unavailableWarningShown) {
            return;
        }

        unavailableWarningShown = true;

        plugin.getLogger().warning("Permission rewards are unavailable. "
                + "Vault and a compatible permissions " + "provider are required.");
    }
}