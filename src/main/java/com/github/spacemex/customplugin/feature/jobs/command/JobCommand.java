package com.github.spacemex.customplugin.feature.jobs.command;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.core.gui.GuiManager;
import com.github.spacemex.customplugin.feature.jobs.definition.YamlJobLoader;
import com.github.spacemex.customplugin.feature.jobs.gui.JobsMenu;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;


public final class JobCommand implements CommandExecutor, TabCompleter {

    private final JobsService jobs;
    private final GuiManager guiManager;
    private final JobAdminCommand adminCommand;

    public JobCommand(JobsService jobs, GuiManager guiManager, Logger logger, YamlJobLoader jobLoader) {
        this.jobs = jobs;
        this.guiManager = guiManager;
        this.adminCommand = new JobAdminCommand(jobs, logger, jobLoader);
    }

    @Override
    public boolean onCommand(@NonNull CommandSender sender, @NonNull Command command, @NonNull String label,
                             @NonNull String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("admin")) {
            adminCommand.execute(sender, Arrays.copyOfRange(args, 1, args.length));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can run this command.");
            return true;
        }

        if (args.length == 0) {
            handleGui(player);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "join" -> {
                if (args.length != 2) {
                    player.sendMessage("/jobs join <jobId>");
                    return true;
                }
                handleJoin(player, args[1]);
            }
            case "leave" -> {
                if (args.length != 2) {
                    player.sendMessage("/jobs leave <jobId>");
                    return true;
                }
                handleLeave(player, args[1]);
            }
            case "info" -> {
                if (args.length != 2) {
                    player.sendMessage("/jobs info <jobId>");
                    return true;
                }
                handleInfo(player, args[1]);
            }
            case "list" -> handleList(player);
            case "profile" -> handleProfile(player);
            case "gui" -> handleGui(player);
            case "help" -> handleHelp(player);
            default -> handleHelp(player);
        }

        return true;
    }

    private void handleHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== Jobs Commands ===");
        player.sendMessage(ChatColor.YELLOW + "/jobs list" + ChatColor.GRAY + " - List available jobs");
        player.sendMessage(ChatColor.YELLOW + "/jobs join <job>" + ChatColor.GRAY + " - Join a job");
        player.sendMessage(ChatColor.YELLOW + "/jobs leave <job>" + ChatColor.GRAY + " - Leave a job");
        player.sendMessage(ChatColor.YELLOW + "/jobs info <job>" + ChatColor.GRAY + " - View job information");
        player.sendMessage(ChatColor.YELLOW + "/jobs profile" + ChatColor.GRAY + " - View your jobs");
        player.sendMessage(ChatColor.YELLOW + "/jobs gui" + ChatColor.GRAY + " - Open Jobs menu");
        player.sendMessage(ChatColor.YELLOW + "/jobs help" + ChatColor.GRAY + " - Display commands");

        if (adminCommand.canUse(player)) {
            player.sendMessage(ChatColor.YELLOW + "/jobs admin" + ChatColor.GRAY + " - Administration commands");
        }
    }

    private void handleList(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== Available Jobs ===");

        var availableJobs = jobs.getAccessibleJobs(player);

        if (availableJobs.isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "No jobs are available to you.");
            return;
        }

        for (Job job : availableJobs) {
            player.sendMessage(ChatColor.YELLOW + job.displayName() + ChatColor.GRAY + " - " + job.id());
        }
    }

    private void handleJoin(Player player, String jobId) {
        NamespacedKey id = parseJobId(jobId);

        if (id == null) {
            player.sendMessage(ChatColor.RED + "Invalid job ID.");
            return;
        }

        var result = jobs.joinJob(player, id);

        String message = switch (result) {
            case SUCCESS -> ChatColor.GREEN + "You joined " + getJobName(id) + "!";
            case PROFILE_NOT_LOADED -> ChatColor.RED + "Your profile is loading. Try again.";
            case JOB_NOT_FOUND -> ChatColor.RED + "That job does not exist.";
            case ALREADY_JOINED -> ChatColor.RED + "You already have this job.";
            case NO_PERMISSION -> ChatColor.RED + "You do not have access to this job.";
            case LIMIT_REACHED -> ChatColor.RED + "You have reached your job limit.";
        };

        player.sendMessage(message);
    }

    private void handleLeave(Player player, String jobId) {
        NamespacedKey id = parseJobId(jobId);

        if (id == null) {
            player.sendMessage(ChatColor.RED + "Invalid job ID.");
            return;
        }

        if (!ensureProfileLoaded(player)) {
            return;
        }

        if (jobs.leaveJob(player, id)) {
            player.sendMessage(ChatColor.GREEN + "You left " + getJobName(id) + ".");
            player.sendMessage(ChatColor.GRAY + "Your progression has been preserved.");
        } else {
            player.sendMessage(ChatColor.RED + "You do not have that job active.");
        }
    }

    private void handleInfo(Player player, String jobId) {
        NamespacedKey id = parseJobId(jobId);

        if (id == null) {
            player.sendMessage(ChatColor.RED + "Invalid job ID.");
            return;
        }

        Job job = jobs.getJob(id).orElse(null);

        if (job == null || !jobs.canAccessJob(player, job)) {
            player.sendMessage(ChatColor.RED + "That job is unavailable.");
            return;
        }

        player.sendMessage(ChatColor.GOLD + "=== " + job.displayName() + " ===");
        player.sendMessage(ChatColor.GRAY + job.description());
        player.sendMessage(ChatColor.YELLOW + "Maximum Level: " + job.maxLevel());

        if (!ensureProfileLoaded(player)) {
            return;
        }

        var progress = jobs.getProgress(player.getUniqueId(), id).orElse(null);

        if (progress == null) {
            player.sendMessage(ChatColor.GRAY + "You have not joined this job.");
            return;
        }

        player.sendMessage(ChatColor.YELLOW + "Level: " + progress.level());

        if (job.isMaxLevel(progress.level())) {
            player.sendMessage(ChatColor.GREEN + "Maximum level reached!");
        } else {
            player.sendMessage(ChatColor.YELLOW + "Experience: " + progress.experience() + " / "
                    + job.getRequiredExperience(progress.level()));
        }

        player.sendMessage(progress.active() ? ChatColor.GREEN + "Status: Active" : ChatColor.RED + "Status: Inactive");
    }

    private void handleProfile(Player player) {
        if (!ensureProfileLoaded(player)) {
            return;
        }

        var profile = jobs.getProfile(player);
        String limit = jobs.hasUnlimitedJobs(player) ? "Unlimited" : String.valueOf(jobs.getJobLimit(player));

        player.sendMessage(ChatColor.GOLD + "=== Your Jobs ===");
        player.sendMessage(ChatColor.YELLOW + "Active Jobs: " + profile.getActiveJobCount() + " / " + limit);

        if (profile.jobs().isEmpty()) {
            player.sendMessage(ChatColor.GRAY + "You have not joined any jobs.");
            return;
        }

        profile.jobs().forEach((id, progress) -> {
            ChatColor color = progress.active() ? ChatColor.GREEN : ChatColor.GRAY;
            player.sendMessage(color + getJobName(id) + ChatColor.YELLOW + " | Level " + progress.level()
                    + ChatColor.GRAY + " | " + progress.experience() + " XP" + " | "
                    + (progress.active() ? "Active" : "Inactive"));
        });
    }

    private boolean ensureProfileLoaded(Player player) {
        if (jobs.isProfileLoaded(player)) {
            return true;
        }

        jobs.requestProfileLoad(player.getUniqueId());
        player.sendMessage(ChatColor.RED + "Your job profile is loading. Try again.");

        return false;
    }

    private NamespacedKey parseJobId(String input) {
        String normalized = input.toLowerCase(Locale.ROOT);

        if (!normalized.contains(":")) {
            normalized = "customplugin:" + normalized;
        }

        return NamespacedKey.fromString(normalized);
    }

    private String getJobName(NamespacedKey id) {
        return jobs.getJob(id).map(Job::displayName).orElse(id.toString());
    }

    @Override
    public List<String> onTabComplete(@NonNull CommandSender sender, @NonNull Command command, @NonNull String alias,
                                      @NonNull String[] args) {
        if (args.length > 1 && args[0].equalsIgnoreCase("admin")) {
            return adminCommand.tabComplete(sender, Arrays.copyOfRange(args, 1, args.length));
        }

        if (args.length == 1) {
            List<String> completions = new ArrayList<>();

            if (sender instanceof Player) {
                completions.addAll(List.of(
                        "gui",
                        "help",
                        "list",
                        "join",
                        "leave",
                        "info",
                        "profile"
                ));
            }

            if (adminCommand.canUse(sender)) {
                completions.add("admin");
            }

            return filterCompletions(completions, args[0]);
        }

        if (!(sender instanceof Player player)) {
            return List.of();
        }

        if (args.length == 2) {
            List<String> completions = switch (args[0].toLowerCase(Locale.ROOT)) {
                case "join" -> {
                    if (!jobs.isProfileLoaded(player)) {
                        yield List.of();
                    }

                    yield jobs.getAccessibleJobs(player).stream().filter(job -> !jobs.hasActiveJob(player, job.id())).map(job -> job.id().toString()).toList();
                }
                case "leave" -> {
                    if (!jobs.isProfileLoaded(player)) {
                        yield List.of();
                    }

                    yield jobs.getProfile(player).getActiveJobs().stream().map(NamespacedKey::toString).toList();
                }
                case "info" -> jobs.getAccessibleJobs(player).stream().map(job -> job.id().toString()).toList();
                default -> List.of();
            };

            return filterCompletions(completions, args[1]);
        }

        return List.of();
    }

    private List<String> filterCompletions(List<String> completions, String input) {
        String prefix = input.toLowerCase(Locale.ROOT);
        return completions.stream().filter(value -> value.startsWith(prefix) ||
                value.startsWith("customplugin:" + prefix)).sorted().toList();
    }

    private void handleGui(Player player) {
        if (!jobs.isProfileLoaded(player)) {
            jobs.requestProfileLoad(player.getUniqueId());
        }
        guiManager.open(player, new JobsMenu(jobs));
    }
}