package com.github.spacemex.customplugin.feature.jobs.builtin;

import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.feature.jobs.builtin.v2.FarmerJob;
import com.github.spacemex.customplugin.feature.jobs.protection.MobSpawnTracker;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import org.bukkit.plugin.java.JavaPlugin;

public final class BuiltinJobs {

    private BuiltinJobs() {}

    public static void register(JavaPlugin plugin, JobsService jobs, PlacedBlockTracker placedBlocks, MobSpawnTracker mobs) {
        if (plugin.getConfig().getBoolean("jobs.enable-builtin", true)) {
            ExcavatorJob.register(plugin,  jobs, placedBlocks);
            FarmerJob.register(plugin,  jobs, placedBlocks);
            FishermanJob.register(plugin,  jobs);
            HunterJob.register(plugin,jobs,mobs);
            LumberjackJob.register(plugin,jobs,placedBlocks);
            MinerJob.register(plugin,jobs,placedBlocks);
            RancherJob.register(plugin,jobs);
        }
    }
}
