package com.github.spacemex.customplugin.feature.items.definition;

import java.util.List;

public record ItemReloadResult(boolean applied, int previousCount, int candidateCount, List<String> errors) {

    public ItemReloadResult {
        errors = List.copyOf(errors);
    }

    public boolean isSuccessful() {
        return errors.isEmpty();
    }
}