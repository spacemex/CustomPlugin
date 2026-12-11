package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

public final class JobPermissions {

    private static final String LIMIT_PREFIX = "customplugin.jobs.limit.";
    private static final String UNLIMITED_PERMISSION = LIMIT_PREFIX + "unlimited";

    private final int defaultLimit;

    public JobPermissions(int defaultLimit) {
        if (defaultLimit < 0) {
            throw new IllegalArgumentException("Default job limit cannot be negative");
        }

        this.defaultLimit = defaultLimit;
    }

    public int getJobLimit(Player player) {
        if (player.hasPermission(UNLIMITED_PERMISSION) || player.isOp() || player.hasPermission("customplugin.*")) {
            return JobsService.UNLIMITED_JOBS;
        }

        int highestLimit = -1;

        for (PermissionAttachmentInfo attachment : player.getEffectivePermissions()) {
            String permission = attachment.getPermission();

            if (!attachment.getValue()) continue;
            if (!permission.startsWith(LIMIT_PREFIX)) continue;
            if (!player.hasPermission(permission)) continue;

            String value = permission.substring(LIMIT_PREFIX.length());

            try {
                int limit = Integer.parseInt(value);

                if (limit >= 0) {
                    highestLimit = Math.max(highestLimit, limit);
                }
            } catch (NumberFormatException ignored) {

            }
        }

        return highestLimit == -1 ? defaultLimit : highestLimit;
    }

    public boolean canAccessJob(Player player, Job job) {
        return player.hasPermission(job.permission()) || player.isOp() || player.hasPermission("customplugin.*");
    }
}
