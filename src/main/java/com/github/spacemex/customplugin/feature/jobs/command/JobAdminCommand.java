package com.github.spacemex.customplugin.feature.jobs.command;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobProgress;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdminOperation;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdminResult;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdministrationService;
import com.github.spacemex.customplugin.feature.jobs.definition.JobReloadResult;
import com.github.spacemex.customplugin.feature.jobs.definition.YamlJobLoader;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class JobAdminCommand {

    private static final String PERMISSION_ROOT = "customplugin.jobs.admin.";
    private static final Map<String, String> PERMISSIONS = Map.of(
            "info", "info",
            "xp", "xp",
            "level", "level",
            "join", "membership",
            "leave", "membership",
            "reset", "reset",
            "save", "save",
            "validate", "validate",
            "reload", "reload"
    );

    private final JobsService jobs;
    private final YamlJobLoader jobLoader;
    private final JobAdministrationService administration;
    private final Logger logger;

    public JobAdminCommand(JobsService jobs, Logger logger, YamlJobLoader jobLoader) {
        this.jobs = Objects.requireNonNull(jobs);
        this.administration = jobs.administration();
        this.logger = Objects.requireNonNull(logger);
        this.jobLoader = Objects.requireNonNull(jobLoader);
    }

    public boolean canUse(CommandSender sender) {
        return PERMISSIONS.values().stream().anyMatch(permission -> sender.hasPermission(PERMISSION_ROOT + permission));
    }

    private boolean hasPermission(CommandSender sender, String command) {
        String permission = PERMISSIONS.get(command);
        return permission != null && sender.hasPermission(PERMISSION_ROOT + permission);
    }

    public void execute(CommandSender sender, String[] args) {
        if (!canUse(sender)) {
            error(sender, "You do not have permission.");
            return;
        }

        if (args.length == 0) {
            showHelp(sender);
            return;
        }

        String command = args[0].toLowerCase(Locale.ROOT);

        if (command.equals("help")) {
            showHelp(sender);
            return;
        }

        if (!PERMISSIONS.containsKey(command)) {
            showHelp(sender);
            return;
        }

        if (!hasPermission(sender, command)) {
            error(sender, "You do not have permission.");
            return;
        }

        try {
            switch (command) {
                case "info" -> handleInfo(sender, args);
                case "save" -> handleSave(sender, args);
                case "xp" -> handleExperience(sender, args);
                case "level" -> handleLevel(sender, args);
                case "join" -> handleMembership(sender, args, JobAdminOperation.FORCE_JOIN);
                case "leave" -> handleMembership(sender, args, JobAdminOperation.FORCE_LEAVE);
                case "reset" -> handleMembership(sender, args, JobAdminOperation.RESET);
                case "validate" -> handleReload(sender, args, false);
                case "reload" -> handleReload(sender, args, true);
            }
        } catch (IllegalArgumentException e) {
            error(sender, e.getMessage());
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "Failed to execute jobs administration command", e);
            error(sender, "Administration operation failed. Check the console.");
        }
    }

    private void handleInfo(CommandSender sender, String[] args) {
        if (args.length != 2) {
            error(sender, "Usage: /jobs admin info <player>");
            return;
        }

        UUID playerId = resolvePlayer(args[1]);

        if (!jobs.isProfileLoaded(playerId)) {
            jobs.requestProfileLoad(playerId);
            loading(sender);
            return;
        }

        var profile = jobs.getProfile(playerId);

        sender.sendMessage(ChatColor.GOLD + "=== Job Profile ===");
        sender.sendMessage(ChatColor.YELLOW + "Player: " + args[1]);
        sender.sendMessage(ChatColor.GRAY + "UUID: " + playerId);
        sender.sendMessage(ChatColor.YELLOW + "Active jobs: " + profile.getActiveJobCount());

        if (profile.jobs().isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "No recorded job progression.");
            return;
        }

        for (var entry : profile.jobs().entrySet()) {
            NamespacedKey id = entry.getKey();
            JobProgress progress = entry.getValue();
            String name = jobs.getJob(id).map(Job::displayName).orElse(id.toString());
            ChatColor color = progress.active() ? ChatColor.GREEN : ChatColor.GRAY;

            sender.sendMessage(color + name
                    + ChatColor.GRAY + " [" + id + "]"
                    + ChatColor.YELLOW + " | Lv. "
                    + progress.level()
                    + ChatColor.WHITE + " | "
                    + progress.experience() + " XP"
                    + color + " | "
                    + (progress.active()
                    ? "Active"
                    : "Inactive")
            );
        }
    }

    private void handleExperience(CommandSender sender, String[] args) {
        if (args.length != 5) {
            error(sender, "Usage: /jobs admin xp <add|remove|set> " + "<player> <job> <amount>");
            return;
        }

        JobAdminOperation operation = switch (args[1].toLowerCase(Locale.ROOT)) {
            case "add" -> JobAdminOperation.ADD_XP;
            case "remove" -> JobAdminOperation.REMOVE_XP;
            case "set" -> JobAdminOperation.SET_XP;
            default -> throw new IllegalArgumentException("Expected add, remove or set.");
        };

        executeOperation(sender, args[2], args[3], operation, parseLong(args[4]));
    }

    private void handleLevel(CommandSender sender, String[] args) {
        if (args.length != 5 || !args[1].equalsIgnoreCase("set")) {
            error(sender, "Usage: /jobs admin level set " + "<player> <job> <level>");
            return;
        }

        executeOperation(sender, args[2], args[3], JobAdminOperation.SET_LEVEL, parseLong(args[4]));
    }

    private void handleMembership(CommandSender sender, String[] args, JobAdminOperation operation) {
        if (args.length != 3) {
            error(sender, "Usage: /jobs admin " + args[0] + " <player> <job>");
            return;
        }

        executeOperation(sender, args[1], args[2], operation, 0L);
    }

    private void handleSave(CommandSender sender, String[] args) {
        if (args.length != 1) {
            error(sender, "Usage: /jobs admin save");
            return;
        }

        administration.requestSave();

        sender.sendMessage(ChatColor.GREEN + "Job profile save requested.");

//        logger.info(sender.getName() + " requested a job profile save.");
    }

    private void executeOperation(CommandSender sender, String target, String jobName, JobAdminOperation operation, long value) {
        UUID playerId = resolvePlayer(target);
        NamespacedKey jobId = parseJobId(jobName);
        JobAdminResult result = administration.apply(playerId, jobId, operation, value);

        switch (result.status()) {
            case SUCCESS -> {
                sender.sendMessage(ChatColor.GREEN + "Successfully updated " + target + "'s " + jobId + " progression.");
                sender.sendMessage(ChatColor.GRAY + "Previous: " + formatProgress(result.previous()));
                sender.sendMessage(ChatColor.YELLOW + "Current: " + formatProgress(result.current()));

                // DEBUG
//                logger.info("[Jobs Admin] "
//                        + sender.getName()
//                        + " performed " + operation
//                        + " player=" + playerId
//                        + " job=" + jobId
//                        + " value=" + value
//                        + " previous=" + result.previous()
//                        + " current=" + result.current());
            }
            case NO_CHANGE -> sender.sendMessage(ChatColor.YELLOW + "No changes were necessary.");
            case PROFILE_LOADING -> loading(sender);
            case JOB_NOT_FOUND -> error(sender, "Unknown or disabled job: " + jobId);
            case PROGRESSION_NOT_FOUND -> error(sender, "This player has no recorded progression for " + jobId);
            case INVALID_VALUE ->
                    error(sender, "The supplied value is invalid or outside " + "the permitted progression range.");
            case MAX_LEVEL_REACHED -> error(sender, "The player has reached the maximum job level.");
        }
    }

    private UUID resolvePlayer(String target) {
        Player online = Bukkit.getPlayerExact(target);

        if (online != null) {
            return online.getUniqueId();
        }

        try {
            UUID id = UUID.fromString(target);

            if (id.toString().equalsIgnoreCase(target)) {
                return id;
            }

        } catch (IllegalArgumentException ignored) {
        }

        throw new IllegalArgumentException("Player not online. Supply the player's UUID " + "to administer an offline profile.");
    }

    private NamespacedKey parseJobId(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);

        if (!normalized.contains(":")) {
            normalized = "customplugin:" + normalized;
        }

        NamespacedKey id = NamespacedKey.fromString(normalized);

        if (id == null) {
            throw new IllegalArgumentException("Invalid job identifier: " + value);
        }

        return id;
    }

    private long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Expected a whole number: " + value);
        }
    }

    private String formatProgress(JobProgress progress) {
        if (progress == null) {
            return "No progression";
        }

        return "Lv. " + progress.level() + " | " + progress.experience() + " XP" + " | " + (progress.active() ? "Active" : "Inactive");
    }

    private void loading(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "Loading player profile. " + "Please repeat the command shortly.");
    }

    private void error(CommandSender sender, String message) {
        sender.sendMessage(ChatColor.RED + message);
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Jobs Administration ===");

        if (hasPermission(sender, "info")) {
            sender.sendMessage("/jobs admin info <player>");
        }

        if (hasPermission(sender, "xp")) {
            sender.sendMessage("/jobs admin xp <add|remove|set> " + "<player> <job> <amount>");
        }

        if (hasPermission(sender, "level")) {
            sender.sendMessage("/jobs admin level set <player> <job> <level>");
        }

        if (hasPermission(sender, "join")) {
            sender.sendMessage("/jobs admin join <player> <job>");
            sender.sendMessage("/jobs admin leave <player> <job>");
        }

        if (hasPermission(sender, "reset")) {
            sender.sendMessage("/jobs admin reset <player> <job>");
        }

        if (hasPermission(sender, "save")) {
            sender.sendMessage("/jobs admin save");
        }

        if (hasPermission(sender, "validate")) {
            sender.sendMessage("/jobs admin validate");
        }

        if (hasPermission(sender, "reload")) {
            sender.sendMessage("/jobs admin reload");
        }

        sender.sendMessage(ChatColor.GRAY + "Use a UUID for offline players.");
    }

    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (!canUse(sender) || args.length == 0) {
            return List.of();
        }

        if (args.length == 1) {
            return filter(PERMISSIONS.keySet().stream().filter(command -> hasPermission(sender, command)).toList(), args[0]);
        }

        String command = args[0].toLowerCase(Locale.ROOT);

        if (!hasPermission(sender, command)) {
            return List.of();
        }

        if (command.equals("save") || command.equals("reload") || command.equals("validate")) {
            return List.of();
        }

        boolean hasSubcommand = command.equals("xp") || command.equals("level");

        if (hasSubcommand && args.length == 2) {
            List<String> options = command.equals("xp") ? List.of("add", "remove", "set") : List.of("set");
            return filter(options, args[1]);
        }

        int playerIndex = hasSubcommand ? 2 : 1;
        int jobIndex = playerIndex + 1;

        if (args.length == playerIndex + 1) {
            List<String> players = Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
            return filter(players, args[playerIndex]);
        }

        if (!command.equals("info") && args.length == jobIndex + 1) {
            List<String> jobIds = jobs.getJobs().stream().map(job -> job.id().toString()).toList();
            return filter(jobIds, args[jobIndex]);
        }

        return List.of();
    }

    private void handleReload(CommandSender sender, String[] args, boolean apply) {
        String command = apply ? "reload" : "validate";

        if (args.length != 1) {
            error(sender, "Usage: /jobs admin " + command);
            return;
        }

        JobReloadResult result = apply ? jobLoader.reload() : jobLoader.validate();

        if (!result.isSuccessful()) {
            sender.sendMessage(ChatColor.RED + "Job " + command + " failed with " + result.errors().size() + " error(s).");

            for (String message : result.errors()) {
                sender.sendMessage(ChatColor.GRAY + "- " + ChatColor.RED + message);
            }

            sender.sendMessage(ChatColor.YELLOW + "No YAML job replacements were applied.");

            logger.warning("[Jobs Admin] " + sender.getName() + " failed to " + command + " YAML jobs: " + result.errors());

            return;
        }

        if (!result.applied()) {
            sender.sendMessage(ChatColor.GREEN + "Job configuration is valid!");
            sender.sendMessage(ChatColor.GRAY + "Enabled job definitions: " + result.candidateCount());
            sender.sendMessage(ChatColor.YELLOW + "No changes were applied.");

            return;
        }

        sender.sendMessage(ChatColor.GREEN + "Successfully reloaded YAML jobs!");
        sender.sendMessage(ChatColor.GRAY + "YAML jobs: " + result.previousCount() + " -> " + result.candidateCount());

        logger.info("[Jobs Admin] " + sender.getName() + " reloaded YAML jobs.");
    }

    private List<String> filter(Collection<String> values, String input) {
        String prefix = input.toLowerCase(Locale.ROOT);
        return values.stream().filter(value -> {
            String lower = value.toLowerCase(Locale.ROOT);
            return lower.startsWith(prefix) || lower.startsWith("customplugin:" + prefix);
        }).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
}