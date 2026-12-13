package com.github.spacemex.customplugin.api.jobs.reward.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record TextRewardData(List<String> lines) {

    public static final int MAX_LINES = 32;
    public static final int MAX_LINE_LENGTH = 1024;

    public TextRewardData {
        Objects.requireNonNull(lines);

        if (lines.isEmpty() || lines.size() > MAX_LINES) {
            throw new IllegalArgumentException("Invalid number of reward lines");
        }

        for (String line : lines) {
            Objects.requireNonNull(line);

            if (line.length() > MAX_LINE_LENGTH) {
                throw new IllegalArgumentException("Reward text exceeds maximum length");
            }

            if (line.codePoints().anyMatch(Character::isISOControl)) {
                throw new IllegalArgumentException("Reward text contains control characters");
            }
        }

        lines = List.copyOf(lines);
    }

    public static TextRewardData commands(List<String> commands) {
        List<String> normalized = new ArrayList<>();

        for (String line : new TextRewardData(commands).lines()) {
            String command = line.strip();

            if (command.startsWith("/")) {
                command = command.substring(1).strip();
            }

            if (command.isBlank()) {
                throw new IllegalArgumentException("Reward command cannot be empty");
            }

            String root = command.split(" ", 2)[0];

            if (!root.matches("[a-zA-Z0-9_.:-]+")) {
                throw new IllegalArgumentException("Invalid reward command name: " + root);
            }

            if (command.contains("{job}")) {
                throw new IllegalArgumentException("Use {job_id} instead of {job} in commands");
            }

            normalized.add(command);
        }

        return new TextRewardData(normalized);
    }
}