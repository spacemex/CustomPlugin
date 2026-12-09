package com.github.spacemex.customplugin.feature.jobs;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.action.JobActionRegistry;
import com.github.spacemex.customplugin.api.jobs.action.JobActionRule;
import com.github.spacemex.customplugin.api.jobs.action.JobActionType;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;

public final class DefaultJobActionRegistry implements JobActionRegistry {

    private final Plugin plugin;
    private final DefaultJobsService jobsService;

    private final Map<NamespacedKey, RegisteredAction> actions = new LinkedHashMap<>();

    public DefaultJobActionRegistry(Plugin plugin, DefaultJobsService jobsService) {
        this.plugin = plugin;
        this.jobsService = jobsService;
    }

    @Override
    public <E extends Event> void registerAction(Plugin owner, JobActionType<E> type, Function<E, Player> playerResolver) {
        registerAction(owner, type, playerResolver, event -> {});
    }

    @Override
    public <E extends Event> void registerRule(Plugin owner, NamespacedKey jobId, JobActionType<E> type, JobActionRule<E> rule) {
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

        action.rules().put(jobId, (player, event) -> rule.getExperience(player, type.eventType().cast(event)));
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

        if (player == null || !player.isOnline()) return;
        if (player.getGameMode() != GameMode.SURVIVAL) return;
        if (!jobsService.isProfileLoaded(player.getUniqueId())) return;

        for (NamespacedKey jobId : jobsService.getProfile(player).getActiveJobs()) {
            JobActionRule<Event> rule = action.rules().get(jobId);

            if (rule == null) continue;

            Job job = jobsService.getJob(jobId).orElse(null);

            if (job == null || !jobsService.canAccessJob(player, job)) continue;

            try {
                long experience = rule.getExperience(player, event);

                if (experience < 0) {
                    throw new IllegalArgumentException("Action experience cannot be negative");
                }

                if (experience == 0) continue;

                jobsService.awardExperience(player, jobId, experience);

            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to process action " + action.type().id() + " for job " + jobId, e);
            }
        }
    }

    @Override
    public boolean unregisterAction(Plugin owner, NamespacedKey actionId) {
        requireMainThread();

        RegisteredAction action = actions.get(actionId);

        if (action == null || action.owner() != owner) return false;

        HandlerList.unregisterAll(action.listener());

        actions.remove(actionId);
        action.rules().clear();

        return true;
    }

    @Override
    public boolean unregisterRule(Plugin owner, NamespacedKey jobId, NamespacedKey actionId) {
        requireMainThread();

        if (!jobsService.ownsJob(owner, jobId)) return false;

        RegisteredAction action = actions.get(actionId);

        return action != null && action.rules().remove(jobId) != null;
    }

    void removeJob(NamespacedKey jobId) {
        actions.values().forEach(action -> action.rules().remove(jobId));
    }

    void unregisterActions(Plugin owner) {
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

    <E extends Event> void registerAction(Plugin owner, JobActionType<E> type, Function<E, Player> playerResolver, Consumer<E> afterDispatch) {
        requireMainThread();

        Objects.requireNonNull(owner);
        Objects.requireNonNull(type);
        Objects.requireNonNull(playerResolver);
        Objects.requireNonNull(afterDispatch);

        if (actions.containsKey(type.id())) {
            throw new IllegalArgumentException("Action already registered: " + type.id());
        }

        Listener listener = new Listener() {};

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

    private record RegisteredAction(Plugin owner, JobActionType<?> type, Listener listener, Map<NamespacedKey, JobActionRule<Event>> rules) {}
}