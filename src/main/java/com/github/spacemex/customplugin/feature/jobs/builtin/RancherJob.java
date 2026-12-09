package com.github.spacemex.customplugin.feature.jobs.builtin;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Sheep;
import org.bukkit.plugin.Plugin;

public final class RancherJob {

    private RancherJob() {
    }

    public static void register(Plugin plugin, JobsService jobs) {
        NamespacedKey id = new NamespacedKey(plugin, "rancher");

        jobs.registerJob(plugin, new Job(
                id,
                "Rancher",
                "Earn experience by raising and caring for animals.",
                Material.SHEARS,
                "customplugin.jobs.rancher",
                100,
                level -> 120L * level
        ));

        jobs.actions().registerRule(plugin, id, JobActions.ENTITY_BREED,
                (player, event) -> event.getEntity() instanceof Animals ? 25L : 0L);
        jobs.actions().registerRule(plugin, id, JobActions.ENTITY_SHEAR,
                (player, event) -> event.getEntity() instanceof Sheep ? 5L : 0L);
        jobs.actions().registerRule(plugin, id, JobActions.ENTITY_TAME,
                (player, event) -> 50L);
    }
}
