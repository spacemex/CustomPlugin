package com.github.spacemex.customplugin.api.jobs.administration;

import org.bukkit.NamespacedKey;

import java.util.UUID;

/**
 * Administrative operations bypass normal membership,
 * permission and reward restrictions.
 * <p>
 * All operations must run on the server thread.
 * <p>
 * If a profile has not been loaded, loading is requested
 * asynchronously and PROFILE_LOADING is returned.
 */
public interface JobAdministrationService {

    JobAdminResult apply(UUID playerId, NamespacedKey jobId, JobAdminOperation operation, long value);

    /**
     * Requests an asynchronous save of dirty profiles.
     * Returning does not guarantee database persistence.
     */
    void requestSave();

    default JobAdminResult addExperience(UUID playerId, NamespacedKey jobId, long amount) {
        return apply(playerId, jobId, JobAdminOperation.ADD_XP, amount);
    }

    default JobAdminResult removeExperience(UUID playerId, NamespacedKey jobId, long amount) {
        return apply(playerId, jobId, JobAdminOperation.REMOVE_XP, amount);
    }

    default JobAdminResult setExperience(UUID playerId, NamespacedKey jobId, long amount) {
        return apply(playerId, jobId, JobAdminOperation.SET_XP, amount);
    }

    default JobAdminResult setLevel(UUID playerId, NamespacedKey jobId, int level) {
        return apply(playerId, jobId, JobAdminOperation.SET_LEVEL, level);
    }

    default JobAdminResult forceJoin(UUID playerId, NamespacedKey jobId) {
        return apply(playerId, jobId, JobAdminOperation.FORCE_JOIN, 0L);
    }

    default JobAdminResult forceLeave(UUID playerId, NamespacedKey jobId) {
        return apply(playerId, jobId, JobAdminOperation.FORCE_LEAVE, 0L);
    }

    default JobAdminResult reset(UUID playerId, NamespacedKey jobId) {
        return apply(playerId, jobId, JobAdminOperation.RESET, 0L);
    }
}