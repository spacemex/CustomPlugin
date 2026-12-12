package com.github.spacemex.customplugin.api.jobs.administration;

import com.github.spacemex.customplugin.api.jobs.JobProgress;

public record JobAdminResult(Status status, JobProgress previous, JobProgress current) {
    public enum Status {

        SUCCESS,
        NO_CHANGE,
        PROFILE_LOADING,
        JOB_NOT_FOUND,
        PROGRESSION_NOT_FOUND,
        INVALID_VALUE,
        MAX_LEVEL_REACHED
    }

    public boolean isSuccessful() {
        return status == Status.SUCCESS;
    }

    public boolean hasChanged() {
        return status == Status.SUCCESS;
    }

    public static JobAdminResult failure(Status status) {
        return new JobAdminResult(status, null, null);
    }
}