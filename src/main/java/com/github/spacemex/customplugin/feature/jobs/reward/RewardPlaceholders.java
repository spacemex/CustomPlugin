package com.github.spacemex.customplugin.feature.jobs.reward;

import com.github.spacemex.customplugin.api.jobs.ExperienceGain;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardContext;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RewardPlaceholders {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z_]+)\\}");

    private RewardPlaceholders() {
    }

    public static String resolve(JobRewardContext context, String text) {
        return resolveInternal(context, text, false);
    }

    public static String resolveCommand(JobRewardContext context, String text) {
        return resolveInternal(context, text, true);
    }

    private static String resolveInternal(JobRewardContext context, String text, boolean command) {
        return PLACEHOLDER.matcher(text).replaceAll(match -> {
            String value = switch (match.group(1)) {

                case "player" -> {
                    String name = context.player().getName();

                    if (command && !name.matches("[a-zA-Z0-9_.-]{1,64}")) {
                        throw new IllegalArgumentException("Unsafe player name for command reward");
                    }

                    yield name;
                }
                case "uuid" -> context.player().getUniqueId().toString();
                case "job" -> {
                    if (command) {
                        throw new IllegalArgumentException("Use {job_id} in command rewards");
                    }

                    yield context.job().displayName();
                }
                case "job_id" -> context.job().id().toString();
                case "level" -> String.valueOf(context.current().level());
                case "previous_level" -> String.valueOf(context.previous().level());
                case "xp" -> String.valueOf(context.current().experience());
                case "xp_gained" ->
                        String.valueOf(context.experienceGain().map(ExperienceGain::awardedExperience).orElse(0L));
                case "levels_gained" -> String.valueOf(context.getLevelsGained());
                case "action" -> context.actionId() == null ? "" : context.actionId().toString();
                case "highest_level" -> String.valueOf(context.current().highestLevel());
                case "milestone_level" ->
                        context.isLevelMilestone() ? String.valueOf(context.milestoneLevel()) : match.group();
                default -> match.group();
            };

            return Matcher.quoteReplacement(value);
        });
    }
}