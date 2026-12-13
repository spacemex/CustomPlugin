package com.github.spacemex.customplugin.feature.jobs.runtime;

import com.github.spacemex.customplugin.api.jobs.ExperienceGain;
import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobProgress;
import com.github.spacemex.customplugin.api.jobs.action.JobActionRegistry;
import com.github.spacemex.customplugin.api.jobs.action.JobActionRule;
import com.github.spacemex.customplugin.api.jobs.action.JobActionType;
import com.github.spacemex.customplugin.api.jobs.reward.*;
import com.github.spacemex.customplugin.feature.jobs.definition.CompiledJobAction;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;

public final class DefaultJobActionRegistry implements JobActionRegistry {

    private final Plugin plugin;
    private final DefaultJobsService jobsService;
    private final JobRewardPolicy rewardPolicy;

    private final Map<NamespacedKey, RegisteredAction> actions = new LinkedHashMap<>();

    public DefaultJobActionRegistry(Plugin plugin, DefaultJobsService jobsService) {
        this.plugin = plugin;
        this.jobsService = jobsService;
        this.rewardPolicy = new JobRewardPolicy(plugin);
    }

    @Override
    public <E extends Event> void registerAction(Plugin owner, JobActionType<E> type, Function<E, Player> playerResolver) {
        registerAction(owner, type, playerResolver, event -> {
        });
    }

    @Override
    public <E extends Event> void registerRule(Plugin owner, NamespacedKey jobId, JobActionType<E> type,
                                               JobActionRule<E> rule) {
        Objects.requireNonNull(rule);
        registerRule(owner, jobId, type,
                (player, event) -> JobRewardPlan.of(rule.getExperience(player, event)), true);
    }

    private <E extends Event> void registerRule(Plugin owner, NamespacedKey jobId, JobActionType<E> type,
                                                JobRewardRule<E> rule, boolean legacy) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(jobId);
        Objects.requireNonNull(type);
        Objects.requireNonNull(rule);

        if (!jobsService.ownsJob(owner, jobId)) {
            throw new IllegalArgumentException("Plugin does not own job: " + jobId);
        }

        RegisteredAction action = actions.get(type.id());

        if (action == null) {
            throw new IllegalArgumentException("Unknown action: " + type.id());
        }

        if (!action.type().equals(type)) {
            throw new IllegalArgumentException("Action type mismatch: " + type.id());
        }

        if (action.rules().containsKey(jobId)) {
            throw new IllegalArgumentException("Job already has a rule for action: " + type.id());
        }

        action.rules().put(jobId, new RegisteredRule((player, event) ->
                rule.getRewards(player, type.eventType().cast(event)), legacy));
    }

    @Override
    public <E extends Event> void registerRewardRule(Plugin owner, NamespacedKey jobId, JobActionType<E> type,
                                                     JobRewardRule<E> rule) {
        registerRule(owner, jobId, type, rule, false);
    }

    private <E extends Event> void dispatch(RegisteredAction action, E event, Function<E, Player> playerResolver) {
        if (actions.get(action.type().id()) != action) return;
        if (action.rules().isEmpty()) return;

        Player player;

        try {
            player = playerResolver.apply(event);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to resolve player for action: " + action.type().id(), e);

            return;
        }

        if (player == null || !player.isOnline()) {
            return;
        }

        if (player.getGameMode() != GameMode.SURVIVAL) {
            return;
        }

        if (!jobsService.isProfileLoaded(player.getUniqueId())) {
            return;
        }

        for (NamespacedKey jobId : jobsService.getProfile(player).getActiveJobs()) {
            RegisteredRule registered = action.rules().get(jobId);

            if (registered == null) {
                continue;
            }

            Job job = jobsService.getJob(jobId).orElse(null);

            if (job == null || !jobsService.canAccessJob(player, job)) {
                continue;
            }

            try {
                JobRewardPlan plan = registered.rule().getRewards(player, event);

                if (plan == null || plan.isEmpty()) continue;

                processRewards(player, job, action.type().id(), plan, registered.legacy());

            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to process action " + action.type().id()
                        + " for job " + jobId, e);
            }
        }
    }

    @Override
    public boolean unregisterAction(Plugin owner, NamespacedKey actionId) {
        requireMainThread();

        RegisteredAction action = actions.get(actionId);

        if (action == null || action.owner() != owner) {
            return false;
        }

        HandlerList.unregisterAll(action.listener());

        actions.remove(actionId);
        action.rules().clear();

        return true;
    }

    @Override
    public boolean unregisterRule(Plugin owner, NamespacedKey jobId, NamespacedKey actionId) {
        requireMainThread();

        if (!jobsService.ownsJob(owner, jobId)) {
            return false;
        }

        RegisteredAction action = actions.get(actionId);

        return action != null && action.rules().remove(jobId) != null;
    }

    public void removeJob(NamespacedKey jobId) {
        actions.values().forEach(action -> action.rules().remove(jobId));
    }

    public void unregisterActions(Plugin owner) {
        for (RegisteredAction action : List.copyOf(actions.values())) {
            if (action.owner() == owner) {
                unregisterAction(owner, action.type().id());
            }
        }
    }

    @Override
    public boolean isRegistered(NamespacedKey actionId) {
        return actions.containsKey(actionId);
    }

    @Override
    public Collection<JobActionType<?>> getActions() {
        return actions.values().stream().<JobActionType<?>>map(RegisteredAction::type).toList();
    }

    void shutdown() {
        for (RegisteredAction action : actions.values()) {
            HandlerList.unregisterAll(action.listener());
            action.rules().clear();
        }

        actions.clear();
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Job actions must be managed on the server thread");
        }
    }

    @Override
    public <E extends Event> void registerAction(Plugin owner, JobActionType<E> type, Function<E, Player> playerResolver,
                                                 Consumer<E> afterDispatch) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(type);
        Objects.requireNonNull(playerResolver);
        Objects.requireNonNull(afterDispatch);

        if (actions.containsKey(type.id())) {
            throw new IllegalArgumentException("Action already registered: " + type.id());
        }

        Listener listener = new Listener() {
        };

        RegisteredAction registered = new RegisteredAction(owner, type, listener, new LinkedHashMap<>());

        plugin.getServer().getPluginManager().registerEvent(type.eventType(), listener, EventPriority.MONITOR,
                (ignored, event) -> {
                    if (!type.eventType().isInstance(event)) return;
                    if (event.isAsynchronous() || !Bukkit.isPrimaryThread()) return;

                    E typedEvent = type.eventType().cast(event);

                    try {
                        dispatch(registered, typedEvent, playerResolver);
                    } finally {
                        afterDispatch.accept(typedEvent);
                    }
                }, plugin, true);

        actions.put(type.id(), registered);
    }

    private void processRewards(Player player, Job job, NamespacedKey actionId, JobRewardPlan plan, boolean legacy) {
        JobProgress previous = jobsService.getProfile(player).getProgress(job.id()).orElse(null);

        if (previous == null || !previous.active()) return;
        if (!jobsService.canAccessJob(player, job)) return;

        var settings = rewardPolicy.resolve(player, job.id(), actionId);

        long experience = settings.calculateExperience(plan.experience());

        BigDecimal money = legacy ? settings.calculateLegacyMoney(plan.experience()) : BigDecimal.ZERO;

        List<JobReward<?>> customRewards = new ArrayList<>();

        for (JobReward<?> reward : plan.rewards()) {
            if (reward.type().equals(JobRewards.MONEY)) {
                BigDecimal value = JobRewards.MONEY.valueType().cast(reward.value());

                if (value.signum() < 0) {
                    throw new IllegalArgumentException("Money reward cannot be negative");
                }

                money = money.add(value);

            } else {
                customRewards.add(reward);
            }
        }

        Optional<ExperienceGain> gain = Optional.empty();

        if (experience > 0) {
            gain = jobsService.awardExperience(player, job.id(), experience, actionId);
        }

        JobRewardContext context = new JobRewardContext(player, job, actionId, previous, gain);

        money = settings.calculateMoney(money, context.getLevelsGained());

        if (money.signum() > 0) {
            grantSafely(context, JobRewards.money(money));
        }

        for (JobReward<?> reward : customRewards) {
            grantSafely(context, reward);
        }
    }

    private void grantSafely(JobRewardContext context, JobReward<?> reward) {
        try {
            jobsService.rewards().grant(context, reward);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to grant reward " + reward.type().id() + " for job "
                    + context.job().id(), e);
        }
    }

    void replaceJobRules(Set<NamespacedKey> replacedJobIds, Collection<CompiledJobAction<?>> replacements) {
        requireMainThread();

        Map<NamespacedKey, Map<NamespacedKey, RegisteredRule>> staged = new LinkedHashMap<>();

        for (var entry : actions.entrySet()) {
            Map<NamespacedKey, RegisteredRule> rules = new LinkedHashMap<>(entry.getValue().rules());
            replacedJobIds.forEach(rules::remove);
            staged.put(entry.getKey(), rules);
        }

        for (CompiledJobAction<?> compiled : replacements) {
            if (!replacedJobIds.contains(compiled.jobId())) {
                throw new IllegalArgumentException("Unexpected replacement job: " + compiled.jobId());
            }

            JobActionType<?> type = compiled.action();
            RegisteredAction registered = actions.get(type.id());

            if (registered == null) {
                throw new IllegalArgumentException("Unknown action: " + type.id());
            }

            if (!registered.type().equals(type)) {
                throw new IllegalArgumentException("Action type mismatch: " + type.id());
            }

            var rules = staged.get(type.id());
            RegisteredRule previous = rules.putIfAbsent(compiled.jobId(), wrapCompiledRule(compiled));

            if (previous != null) {
                throw new IllegalArgumentException("Duplicate action rule for " + compiled.jobId() + ": " + type.id());
            }
        }

        for (var entry : staged.entrySet()) {
            var rules = actions.get(entry.getKey()).rules();
            rules.clear();
            rules.putAll(entry.getValue());
        }
    }

    private <E extends Event> RegisteredRule wrapCompiledRule(CompiledJobAction<E> compiled) {
        return new RegisteredRule((player, event) -> compiled.rule()
                .getRewards(player, compiled.action().eventType().cast(event)), false);
    }

    private record RegisteredRule(JobRewardRule<Event> rule, boolean legacy) {
    }

    private record RegisteredAction(Plugin owner, JobActionType<?> type, Listener listener,
                                    Map<NamespacedKey, RegisteredRule> rules) {
    }
}