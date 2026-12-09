package com.github.spacemex.customplugin.api.jobs;

public enum JoinJobResult {
    SUCCESS,
    PROFILE_NOT_LOADED,
    JOB_NOT_FOUND,
    ALREADY_JOINED,
    NO_PERMISSION,
    LIMIT_REACHED;

    public boolean isSuccessful() {
        return this == SUCCESS;
    }
}
