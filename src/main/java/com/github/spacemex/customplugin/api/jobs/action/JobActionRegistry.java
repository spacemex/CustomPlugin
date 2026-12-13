package com.github.spacemex.customplugin.api.jobs.action;

import com.github.spacemex.customplugin.api.jobs.reward.JobRewardRule;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * All operations must be performed on the server thread.
 */
public interface JobActionRegistry {

    /**
     * Registers an event-backed job action.
     * <p>
     * The player resolver should return null when
     * the event does not represent a qualifying action.
     */
    @Deprecated
    <E extends Event> void registerAction(Plugin owner, JobActionType<E> type, Function<E, Player> playerResolver);

    /**
     * Registers an action with a post-dispatch callback.
     * <p>
     * The callback runs after dispatch for accepted synchronous
     * events, including when no player or reward rule qualifies.
     */
    <E extends Event> void registerAction(Plugin owner, JobActionType<E> type, Function<E, Player> playerResolver,
                                          Consumer<E> afterDispatch);

    <E extends Event> void registerRule(Plugin owner, NamespacedKey jobId, JobActionType<E> type, JobActionRule<E> rule);

    boolean unregisterAction(Plugin owner, NamespacedKey actionId);

    boolean unregisterRule(Plugin owner, NamespacedKey jobId, NamespacedKey actionId);

    boolean isRegistered(NamespacedKey actionId);

    Collection<JobActionType<?>> getActions();

    <E extends Event> void registerRewardRule(Plugin owner, NamespacedKey jobId, JobActionType<E> type, JobRewardRule<E> rule);

    default Optional<JobActionType<?>> getAction(NamespacedKey id) {
        return getActions().stream().filter(action -> action.id().equals(id)).findFirst();
    }
}
