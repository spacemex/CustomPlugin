package com.github.spacemex.customplugin.api.jobs;

import com.github.spacemex.customplugin.api.jobs.action.JobActionRegistry;
import com.github.spacemex.customplugin.api.jobs.administration.JobAdministrationService;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionRegistry;
import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurveRegistry;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardRegistry;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface JobsService {

    int UNLIMITED_JOBS = Integer.MAX_VALUE;

    JobActionRegistry actions();

    void registerJob(Plugin owner, Job job);

    boolean unregisterJob(Plugin owner, NamespacedKey id);

    void unregisterJobs(Plugin owner);

    Optional<Job> getJob(NamespacedKey id);

    Collection<Job> getJobs();

    boolean isRegistered(NamespacedKey id);

    int getJobLimit(Player player);

    boolean canAccessJob(Player player, Job job);

    /**
     * Returns an immutable snapshot of a loaded profile.
     *
     * @throws IllegalStateException if the profile
     *                               has not finished loading
     */
    PlayerJobProfile getProfile(UUID playerId);

    JoinJobResult joinJob(Player player, NamespacedKey id);

    boolean leaveJob(UUID playerId, NamespacedKey id);

    Optional<ExperienceGain> awardExperience(Player player, NamespacedKey id, long amount);

    /**
     * Returns whether this player's job profile
     * is available in memory.
     */
    boolean isProfileLoaded(UUID playerId);

    /**
     * Requests an asynchronous profile load.
     * <p>
     * Must be called from the server thread/
     * Already loaded or pending profiles are ignored.
     */
    void requestProfileLoad(UUID playerId);

    JobRewardRegistry rewards();

    JobConditionRegistry conditions();

    ExperienceCurveRegistry curves();

    JobAdministrationService administration();

    default boolean isProfileLoaded(Player player) {
        return isProfileLoaded(player.getUniqueId());
    }

    default boolean hasUnlimitedJobs(Player player) {
        return getJobLimit(player) == UNLIMITED_JOBS;
    }

    default Collection<Job> getAccessibleJobs(Player player) {
        return getJobs().stream().filter(job -> canAccessJob(player, job)).toList();
    }

    default PlayerJobProfile getProfile(Player player) {
        return getProfile(player.getUniqueId());
    }

    default Optional<JobProgress> getProgress(UUID playerId, NamespacedKey id) {
        return getProfile(playerId).getProgress(id);
    }

    default boolean leaveJob(Player player, NamespacedKey id) {
        return leaveJob(player.getUniqueId(), id);
    }

    default boolean hasActiveJob(Player player, NamespacedKey id) {
        return getProfile(player.getUniqueId()).isActive(id);
    }

    default int getActiveJobCount(Player player) {
        return getProfile(player).getActiveJobCount();
    }

    default boolean canJoinMoreJobs(Player player) {
        return hasUnlimitedJobs(player) || getActiveJobCount(player) < getJobLimit(player);
    }
}
