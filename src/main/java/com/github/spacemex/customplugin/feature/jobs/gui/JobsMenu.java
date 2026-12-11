package com.github.spacemex.customplugin.feature.jobs.gui;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobProgress;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.core.gui.GuiItem;
import com.github.spacemex.customplugin.core.gui.GuiMenu;
import com.github.spacemex.customplugin.core.gui.GuiPage;
import com.github.spacemex.customplugin.core.gui.GuiSession;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class JobsMenu implements GuiMenu {

    private static final int PAGE_SIZE = 45;
    private final JobsService jobs;
    private int page = 0;
    private NamespacedKey selectedJob;

    public JobsMenu(JobsService jobs) {
        this.jobs = jobs;
    }

    @Override
    public String getTitle() {
        return ChatColor.DARK_GRAY + "Jobs";
    }

    @Override
    public int getSize() {
        return 54;
    }

    @Override
    public boolean shouldAutoRefresh() {
        return true;
    }

    @Override
    public void render(GuiSession session, Player player) {
        renderFooter(session);

        if (!jobs.isProfileLoaded(player)) {
            renderLoading(session);
            return;
        }

        if (selectedJob != null) {
            Job job = jobs.getJob(selectedJob).orElse(null);

            if (job != null && jobs.canAccessJob(player, job)) {
                renderDetails(session, player, job);
                return;
            }

            selectedJob = null;
        }

        renderJobList(session, player);
    }

    private void renderFooter(GuiSession session) {
        session.fill(45, 54, GuiItem.of(Material.GRAY_STAINED_GLASS_PANE, " "));

        session.setButton(53, GuiItem.of(Material.BARRIER, ChatColor.RED + "Close"), Player::closeInventory);
    }

    private void renderLoading(GuiSession session) {

        session.setButton(22, GuiItem.of(
                Material.CLOCK,
                ChatColor.YELLOW + "Loading Profile...",
                ChatColor.GRAY + "Your job profile is not ready.",
                ChatColor.YELLOW + "Click to retry."), player -> jobs.requestProfileLoad(player.getUniqueId()));
    }

    private void renderJobList(GuiSession session, Player player) {
        List<Job> availableJobs = jobs.getAccessibleJobs(player).stream().sorted(
                Comparator.comparing(Job::displayName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(job -> job.id().toString())).toList();

        GuiPage<Job> currentPage = GuiPage.of(availableJobs, page, PAGE_SIZE);
        page = currentPage.index();
        int slot = 0;

        for (Job job : currentPage.entries()) {
            JobProgress progress = jobs.getProgress(player.getUniqueId(), job.id()).orElse(null);
            List<String> lore = buildJobLore(job, progress);

            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to manage job");

            session.setButton(slot++, GuiItem.of(getIcon(job), getJobDisplayName(job, progress), lore),
                    clickedPlayer -> selectedJob = job.id());
        }

        if (availableJobs.isEmpty()) {

            session.setItem(22, GuiItem.of(Material.BARRIER, ChatColor.RED + "No Available Jobs",
                    ChatColor.GRAY + "You do not have access to any jobs."));
        }

        renderProfileSummary(session, player, currentPage);

        if (currentPage.hasPrevious()) {
            session.setButton(45, GuiItem.of(Material.ARROW, ChatColor.YELLOW + "Previous Page"),
                    clickedPlayer -> page--);
        }

        if (currentPage.hasNext()) {
            session.setButton(52, GuiItem.of(Material.ARROW, ChatColor.YELLOW + "Next Page"),
                    clickedPlayer -> page++);
        }
    }

    private void renderProfileSummary(GuiSession session, Player player, GuiPage<Job> currentPage) {
        int activeJobs = jobs.getActiveJobCount(player);
        String limit = jobs.hasUnlimitedJobs(player) ? "Unlimited" : String.valueOf(jobs.getJobLimit(player));

        session.setItem(49, GuiItem.of(
                Material.BOOK,
                ChatColor.GOLD + "Your Job Profile",
                ChatColor.GRAY
                        + "Active Jobs: "
                        + ChatColor.WHITE
                        + activeJobs + " / " + limit,
                "",
                ChatColor.GRAY
                        + "Page: "
                        + currentPage.displayPage()
                        + " / "
                        + currentPage.totalPages()));
    }

    private void renderDetails(GuiSession session, Player player, Job job) {
        JobProgress progress = jobs.getProgress(player.getUniqueId(), job.id()).orElse(null);

        session.setItem(13, GuiItem.of(getIcon(job), getJobDisplayName(job, progress),
                job.description(), "", ChatColor.GRAY + "Job ID: " + job.id()));

        session.setItem(22, GuiItem.of(Material.EXPERIENCE_BOTTLE, ChatColor.GOLD + "Job Progression",
                buildJobLore(job, progress)));

        if (progress != null && progress.active()) {
            session.setButton(31, GuiItem.of(Material.RED_CONCRETE,
                            ChatColor.RED + "Leave Job",
                            ChatColor.GRAY + "Click to leave this job.",
                            "",
                            ChatColor.YELLOW + "Your progression will be preserved."),
                    clickedPlayer -> leaveJob(clickedPlayer, job.id()));

        } else if (jobs.canJoinMoreJobs(player)) {
            session.setButton(31, GuiItem.of(Material.LIME_CONCRETE,
                            ChatColor.GREEN + (progress == null ? "Join Job" : "Rejoin Job"),
                            ChatColor.GRAY + "Click to activate this job."),
                    clickedPlayer -> joinJob(clickedPlayer, job.id()));

        } else {
            session.setItem(31, GuiItem.of(Material.BARRIER, ChatColor.RED + "Job Limit Reached",
                    ChatColor.GRAY + "Leave another job before joining."));
        }

        session.setButton(45, GuiItem.of(Material.ARROW, ChatColor.YELLOW + "Back"),
                clickedPlayer -> selectedJob = null);
    }

    private List<String> buildJobLore(Job job, JobProgress progress) {
        List<String> lore = new ArrayList<>();

        lore.add(ChatColor.GRAY + job.description());
        lore.add("");

        if (progress == null) {
            lore.add(ChatColor.YELLOW + "Maximum Level: " + ChatColor.WHITE + job.maxLevel());
            lore.add(ChatColor.GRAY + "Status: Not Joined");

            return lore;
        }

        lore.add(ChatColor.YELLOW + "Level: " + ChatColor.WHITE + progress.level() + " / " + job.maxLevel());

        if (job.isMaxLevel(progress.level())) {
            lore.add(ChatColor.GREEN + "Maximum Level Reached!");
        } else {
            long required = job.getRequiredExperience(progress.level());
            lore.add(createProgressBar(progress.experience(), required, 20));
            lore.add(ChatColor.GRAY + String.valueOf(progress.experience()) + " / " + required + " XP");
        }

        lore.add("");
        lore.add(progress.active() ? ChatColor.GREEN + "Status: Active" : ChatColor.RED + "Status: Inactive");

        return lore;
    }

    private String createProgressBar(long current, long maximum, int length) {
        double percentage = maximum <= 0 ? 1.0 : (double) current / maximum;
        percentage = Math.max(0.0, Math.min(1.0, percentage));
        int filled = (int) Math.floor(percentage * length);

        return ChatColor.GREEN + "|".repeat(filled) + ChatColor.DARK_GRAY + "|".repeat(length - filled);
    }

    private String getJobDisplayName(Job job, JobProgress progress) {
        boolean active = progress != null && progress.active();
        return (active ? ChatColor.GREEN : ChatColor.YELLOW) + job.displayName();
    }

    private Material getIcon(Job job) {
        Material material = job.icon();
        return material.isItem() && !material.isAir() ? material : Material.PAPER;
    }

    private void joinJob(Player player, NamespacedKey jobId) {
        var result = jobs.joinJob(player, jobId);

        String message = switch (result) {
            case SUCCESS -> ChatColor.GREEN + "You joined " + getJobName(jobId) + "!";
            case PROFILE_NOT_LOADED -> ChatColor.RED + "Your profile is still loading.";
            case JOB_NOT_FOUND -> ChatColor.RED + "That job is unavailable.";
            case ALREADY_JOINED -> ChatColor.RED + "You already have this job.";
            case NO_PERMISSION -> ChatColor.RED + "You cannot access this job.";
            case LIMIT_REACHED -> ChatColor.RED + "You have reached your job limit.";
        };

        player.sendMessage(message);
    }

    private void leaveJob(Player player, NamespacedKey jobId) {
        if (jobs.leaveJob(player, jobId)) {
            player.sendMessage(ChatColor.GREEN + "You left " + getJobName(jobId) + ". Your progression was preserved.");
        } else {
            player.sendMessage(ChatColor.RED + "Unable to leave that job.");
        }
    }

    private String getJobName(NamespacedKey id) {
        return jobs.getJob(id).map(Job::displayName).orElse(id.toString());
    }
}