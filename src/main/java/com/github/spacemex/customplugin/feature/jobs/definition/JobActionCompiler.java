package com.github.spacemex.customplugin.feature.jobs.definition;

import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActionType;
import com.github.spacemex.customplugin.api.jobs.condition.JobCondition;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionContext;
import com.github.spacemex.customplugin.api.jobs.reward.JobReward;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardPlan;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Event;

import java.math.BigDecimal;
import java.util.*;

public final class JobActionCompiler {

    private static final Set<String> ALLOWED_FIELDS = Set.of("type", "conditions", "xp", "rewards");

    private final JobsService jobs;

    public JobActionCompiler(JobsService jobs) {
        this.jobs = Objects.requireNonNull(jobs);
    }

    public List<CompiledJobAction<?>> compile(NamespacedKey jobId, Object rawActions) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Job actions must be compiled on the server thread");
        }

        Objects.requireNonNull(jobId);

        if (!(rawActions instanceof List<?> entries) || entries.isEmpty()) {
            throw new IllegalArgumentException("Actions must be a non-empty list");
        }

        Map<JobActionType<?>, List<RawRule>> grouped = new LinkedHashMap<>();

        for (int index = 0; index < entries.size(); index++) {
            try {
                Map<?, ?> entry = requireMap(entries.get(index), "action");

                validateFields(entry);

                NamespacedKey actionId = parseId(entry.get("type"));

                JobActionType<?> action = jobs.actions().getAction(actionId)
                        .orElseThrow(() -> new IllegalArgumentException("Unknown action: " + actionId));

                grouped.computeIfAbsent(action, ignored -> new ArrayList<>()).add(new RawRule(index, entry));

            } catch (RuntimeException e) {
                throw invalidRule(jobId, index, e);
            }
        }

        List<CompiledJobAction<?>> compiled = new ArrayList<>();

        for (var entry : grouped.entrySet()) {
            compiled.add(compileAction(jobId, entry.getKey(), entry.getValue()));
        }

        return List.copyOf(compiled);
    }

    private <E extends Event> CompiledJobAction<E> compileAction(NamespacedKey jobId, JobActionType<E> action,
                                                                 List<RawRule> rules) {
        List<CompiledBranch<E>> branches = new ArrayList<>();

        for (RawRule rule : rules) {
            try {
                branches.add(compileBranch(action, rule.values()));
            } catch (RuntimeException e) {
                throw invalidRule(jobId, rule.index(), e);
            }
        }

        List<CompiledBranch<E>> compiled = List.copyOf(branches);

        return new CompiledJobAction<>(jobId, action, (player, event) -> {
            if (!jobs.isProfileLoaded(player)) {
                return JobRewardPlan.none();
            }

            var progress = jobs.getProgress(player.getUniqueId(), jobId).orElse(null);

            if (progress == null || !progress.active()) {
                return JobRewardPlan.none();
            }

            var context = new JobConditionContext(player, jobId, action.id(), progress);

            for (CompiledBranch<E> branch : compiled) {
                if (branch.matches(context, event)) {
                    return branch.reward();
                }
            }

            return JobRewardPlan.none();
        });
    }

    private <E extends Event> CompiledBranch<E> compileBranch(JobActionType<E> action, Map<?, ?> entry) {
        List<JobCondition<E>> conditions = compileConditions(action, entry);
        JobRewardPlan reward = compileReward(entry);

        return new CompiledBranch<>(List.copyOf(conditions), reward);
    }

    private <E extends Event> List<JobCondition<E>> compileConditions(JobActionType<E> action, Map<?, ?> entry) {
        Map<?, ?> definitions = optionalMap(entry, "conditions");
        List<JobCondition<E>> compiled = new ArrayList<>();
        Set<NamespacedKey> seen = new HashSet<>();

        for (var definition : definitions.entrySet()) {
            NamespacedKey id = parseId(definition.getKey());

            if (!seen.add(id)) {
                throw new IllegalArgumentException("Duplicate condition: " + id);
            }

            compiled.add(jobs.conditions().compile(id, action, definition.getValue()));
        }

        return compiled;
    }

    private JobRewardPlan compileReward(Map<?, ?> entry) {
        if (!entry.containsKey("xp") && !entry.containsKey("rewards")) {
            throw new IllegalArgumentException("Action must define xp or rewards");
        }

        long experience = entry.containsKey("xp") ? parseExperience(entry.get("xp")) : 0L;
        Map<?, ?> definitions = optionalMap(entry, "rewards");
        List<JobReward<?>> rewards = new ArrayList<>();
        Set<NamespacedKey> seen = new HashSet<>();

        for (var definition : definitions.entrySet()) {
            NamespacedKey id = parseId(definition.getKey());

            if (!seen.add(id)) {
                throw new IllegalArgumentException("Duplicate reward: " + id);
            }

            rewards.add(jobs.rewards().deserialize(id, definition.getValue()));
        }

        return new JobRewardPlan(experience, rewards);
    }

    private static long parseExperience(Object value) {
        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Experience must be a whole number");
        }

        long result;

        try {
            result = new BigDecimal(value.toString()).longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Invalid experience value: " + value, e);
        }

        if (result < 0) {
            throw new IllegalArgumentException("Experience cannot be negative");
        }

        return result;
    }

    private static NamespacedKey parseId(Object value) {
        if (!(value instanceof String name) || name.isBlank()) {
            throw new IllegalArgumentException("Expected a namespaced identifier: " + value);
        }

        String normalized = name.trim();

        if (!normalized.contains(":")) {
            normalized = "customplugin:" + normalized;
        }

        NamespacedKey id = NamespacedKey.fromString(normalized);

        if (id == null) {
            throw new IllegalArgumentException("Invalid identifier: " + name);
        }

        return id;
    }

    private static Map<?, ?> requireMap(Object value, String field) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }

        throw new IllegalArgumentException("Expected a mapping for: " + field);
    }

    private static Map<?, ?> optionalMap(Map<?, ?> parent, String field) {
        if (!parent.containsKey(field)) {
            return Map.of();
        }

        return requireMap(parent.get(field), field);
    }

    private static void validateFields(Map<?, ?> entry) {
        for (Object key : entry.keySet()) {
            if (!(key instanceof String name) || !ALLOWED_FIELDS.contains(name)) {
                throw new IllegalArgumentException("Unknown action property: " + key);
            }
        }
    }

    private static IllegalArgumentException invalidRule(NamespacedKey jobId, int index, RuntimeException cause) {
        return new IllegalArgumentException("Job " + jobId + ", actions[" + index + "]: " + cause.getMessage(), cause);
    }

    private record RawRule(int index, Map<?, ?> values) {
    }

    private record CompiledBranch<E extends Event>(List<JobCondition<E>> conditions, JobRewardPlan reward) {
        boolean matches(JobConditionContext context, E event) {
            for (JobCondition<E> condition : conditions) {
                if (!condition.test(context, event)) {
                    return false;
                }
            }

            return true;
        }
    }
}