package com.github.spacemex.customplugin.feature.jobs.definition;

import java.util.List;

public record JobReloadResult(boolean applied, int previousCount, int candidateCount, List<String> errors) {

    public JobReloadResult {
        errors = List.copyOf(errors);
    }

    public boolean isSuccessful() {
        return errors.isEmpty();
    }
}