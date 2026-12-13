package com.github.spacemex.customplugin.api.jobs.reward.data;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public record PermissionRewardData(List<String> permissions) {

    public static final int MAX_PERMISSIONS = 32;
    public static final int MAX_PERMISSION_LENGTH = 255;

    public PermissionRewardData {
        Objects.requireNonNull(permissions);

        if (permissions.isEmpty() || permissions.size() > MAX_PERMISSIONS) {
            throw new IllegalArgumentException("Invalid number of reward permissions");
        }

        Set<String> normalized = new LinkedHashSet<>();

        for (String permission : permissions) {
            Objects.requireNonNull(permission);
            String node = permission.strip().toLowerCase(Locale.ROOT);

            if (node.length() > MAX_PERMISSION_LENGTH || !node.matches("[a-z0-9_-]+(?:\\.[a-z0-9_-]+)*")) {
                throw new IllegalArgumentException("Invalid reward permission: " + permission);
            }

            normalized.add(node);
        }

        permissions = List.copyOf(normalized);
    }
}