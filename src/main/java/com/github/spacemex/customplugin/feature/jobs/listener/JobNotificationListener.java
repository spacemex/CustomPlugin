package com.github.spacemex.customplugin.feature.jobs.listener;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.event.JobExperienceGainEvent;
import com.github.spacemex.customplugin.api.jobs.event.JobLevelUpEvent;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

public final class JobNotificationListener implements Listener {

    private final Plugin plugin;
    private final JobsService jobs;

    public JobNotificationListener(Plugin plugin, JobsService jobs) {
        this.plugin = plugin;
        this.jobs = jobs;
    }

    @EventHandler
    public void onExperienceGain(JobExperienceGainEvent event) {
        if (!plugin.getConfig().getBoolean("jobs.notifications.experience", true)) return;

        Player player = Bukkit.getPlayer(event.getPlayerId());

        if (player == null) {
            return;
        }

        Job job = jobs.getJob(event.getJobId()).orElse(null);

        if (job == null) {
            return;
        }

        var gain = event.getGain();
        var progress = gain.current();

        String experienceText = job.isMaxLevel(progress.level()) ? "MAX LEVEL" : progress.experience()
                + "/" + job.getRequiredExperience(progress.level());
        String message = ChatColor.GREEN + "+" + gain.awardedExperience() + " XP "
                + ChatColor.GRAY + "| " + ChatColor.GOLD + job.displayName() + ChatColor.YELLOW + " Lv. " + progress.level()
                + ChatColor.GRAY + " | " + ChatColor.WHITE + experienceText;

        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacy(message));
    }

    @EventHandler
    public void onLevelUp(JobLevelUpEvent event) {
        if (!plugin.getConfig().getBoolean("jobs.notifications.level-up", true)) {
            return;
        }

        Player player = Bukkit.getPlayer(event.getPlayerId());

        if (player == null) {
            return;
        }

        Job job = jobs.getJob(event.getJobId()).orElse(null);

        if (job == null) {
            return;
        }

        player.sendMessage(ChatColor.GOLD + "[Jobs] " + ChatColor.GREEN + job.displayName() + " Level Up! " + ChatColor.YELLOW
                + event.getPreviousLevel() + " -> " + event.getNewLevel());

        if (plugin.getConfig().getBoolean("jobs.notifications.level-up-sound", true)) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
        }
    }
}
