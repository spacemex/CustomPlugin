package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.ExperienceGain;
import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardContext;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

final class LevelRewardDispatcher {

    private static final NamespacedKey ACTION_ID = new NamespacedKey(PLUGIN_ID, "level_milestone");

    private final Plugin plugin;
    private final DefaultJobRewardRegistry rewards;

    LevelRewardDispatcher(Plugin plugin, DefaultJobRewardRegistry rewards) {
        this.plugin = Objects.requireNonNull(plugin);
        this.rewards = Objects.requireNonNull(rewards);
    }

    void dispatch(Player player, Job job, ExperienceGain gain) {
        if (job.levelRewards().isEmpty()) {
            return;
        }

        int previousHighest = gain.previous().highestLevel();
        int currentHighest = gain.current().highestLevel();

        if (currentHighest <= previousHighest) {
            return;
        }

        for (var entry : job.levelRewards().entrySet()) {
            int milestoneLevel = entry.getKey();

            if (milestoneLevel <= previousHighest || milestoneLevel > currentHighest) {
                continue;
            }

            JobRewardContext context = new JobRewardContext(player, job, ACTION_ID, gain.previous(), Optional.of(gain), milestoneLevel);

            for (var reward : entry.getValue()) {
                try {
                    rewards.grant(context, reward);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Failed to grant level " + milestoneLevel
                            + " reward " + reward.type().id()
                            + " for job " + job.id()
                            + " to player " + player.getUniqueId(), e);
                }
            }
        }
    }
}