package com.github.spacemex.customplugin.api.jobs.registration;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.action.JobActionRule;
import com.github.spacemex.customplugin.api.jobs.action.JobActionType;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionFactory;
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionType;
import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurveFactory;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardDeserializer;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardHandler;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardRule;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardType;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

public final class JobRegistrar {

    private final Plugin owner;
    private final JobsService jobs;

    private final List<BooleanSupplier> rollbackActions = new ArrayList<>();
    private RegistrationPhase currentPhase;

    private JobRegistrar(Plugin owner, JobsService jobs) {
        this.owner = Objects.requireNonNull(owner);
        this.jobs = Objects.requireNonNull(jobs);
    }

    /**
     * Registers all annotated methods in the supplied modules.
     * <p>
     * Returns the number of successfully registered components.
     * Must be called on the server thread.
     */
    public static int register(Plugin owner, JobsService jobs, Object... modules) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Components must be registered on the server thread");
        }

        JobRegistrar registrar = new JobRegistrar(owner, jobs);
        List<RegistrationMethod> methods = discoverMethods(modules);

        try {
            for (RegistrationMethod entry : methods) {
                registrar.currentPhase = entry.phase();
                registrar.invoke(entry);
            }

            return registrar.rollbackActions.size();

        } catch (RuntimeException e) {
            registrar.currentPhase = null;
            registrar.rollback(e);
            throw e;
        } finally {
            registrar.currentPhase = null;
            registrar.rollbackActions.clear();
        }
    }

    private static List<RegistrationMethod> discoverMethods(Object[] modules) {
        Objects.requireNonNull(modules);
        List<RegistrationMethod> methods = new ArrayList<>();

        for (int i = 0; i < modules.length; i++) {
            Object module = Objects.requireNonNull(modules[i]);
            Class<?> type = module.getClass();

            for (Method method : type.getDeclaredMethods()) {
                RegisterComponent annotation = method.getAnnotation(RegisterComponent.class);

                if (annotation == null) {
                    continue;
                }

                validateMethod(method);
                methods.add(new RegistrationMethod(module, method, annotation.value(), i));
            }
        }

        methods.sort(Comparator.comparing(RegistrationMethod::phase).thenComparingInt(RegistrationMethod::moduleIndex)
                .thenComparing(entry -> entry.method().getName()));

        return methods;
    }

    private static void validateMethod(Method method) {
        int modifiers = method.getModifiers();

        boolean valid = Modifier.isPublic(modifiers) && !Modifier.isStatic(modifiers)
                && Modifier.isPublic(method.getDeclaringClass().getModifiers())
                && method.getReturnType() == void.class && method.getParameterCount() == 1
                && method.getParameterTypes()[0] == JobRegistrar.class;

        if (!valid) {
            throw new IllegalArgumentException("Invalid registration method: " + method.toGenericString());
        }
    }

    private void invoke(RegistrationMethod entry) {
        try {
            entry.method().invoke(entry.module(), this);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Component registration failed: " + entry.method().toGenericString(), e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access registration method: " + entry.method().toGenericString(), e);
        }
    }

    private void rollback(RuntimeException cause) {
        for (int i = rollbackActions.size() - 1; i >= 0; i--) {
            try {
                if (!rollbackActions.get(i).getAsBoolean()) {
                    cause.addSuppressed(new IllegalStateException("Component rollback returned false"));
                }

            } catch (RuntimeException e) {
                cause.addSuppressed(e);
            }
        }
    }

    private void requirePhase(RegistrationPhase expected) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Registration must run on the server thread");
        }

        if (currentPhase != expected) {
            throw new IllegalStateException("Expected registration phase " + expected + ", but current phase is " + currentPhase);
        }
    }

    public <E extends Event> void action(JobActionType<E> type, Function<E, Player> resolver) {
        requirePhase(RegistrationPhase.ACTION);
        jobs.actions().registerAction(owner, type, resolver);
        rollbackActions.add(() -> jobs.actions().unregisterAction(owner, type.id()));
    }

    public <E extends Event> void action(JobActionType<E> type, Function<E, Player> resolver, Consumer<E> afterDispatch) {
        requirePhase(RegistrationPhase.ACTION);
        jobs.actions().registerAction(owner, type, resolver, afterDispatch);
        rollbackActions.add(() -> jobs.actions().unregisterAction(owner, type.id()));
    }

    public <E extends Event> void condition(JobConditionType<E> type, JobConditionFactory<E> factory) {
        requirePhase(RegistrationPhase.CONDITION);
        jobs.conditions().register(owner, type, factory);
        rollbackActions.add(() -> jobs.conditions().unregister(owner, type.id()));
    }

    public void curve(NamespacedKey id, ExperienceCurveFactory factory) {
        requirePhase(RegistrationPhase.CURVE);
        jobs.curves().register(owner, id, factory);
        rollbackActions.add(() -> jobs.curves().unregister(owner, id));
    }

    public <T> void reward(JobRewardType<T> type, JobRewardHandler<T> handler, JobRewardDeserializer<T> deserializer) {
        requirePhase(RegistrationPhase.REWARD);
        jobs.rewards().register(owner, type, handler, deserializer);
        rollbackActions.add(() -> jobs.rewards().unregister(owner, type.id()));
    }

    public void job(Job job) {
        requirePhase(RegistrationPhase.JOB);
        jobs.registerJob(owner, job);
        rollbackActions.add(() -> jobs.unregisterJob(owner, job.id()));
    }

    public <E extends Event> void rule(NamespacedKey jobId, JobActionType<E> action, JobActionRule<E> rule) {
        requirePhase(RegistrationPhase.RULE);
        jobs.actions().registerRule(owner, jobId, action, rule);
        rollbackActions.add(() -> jobs.actions().unregisterRule(owner, jobId, action.id()));
    }

    public <E extends Event> void rewardRule(NamespacedKey jobId, JobActionType<E> action, JobRewardRule<E> rule) {
        requirePhase(RegistrationPhase.RULE);
        jobs.actions().registerRewardRule(owner, jobId, action, rule);
        rollbackActions.add(() -> jobs.actions().unregisterRule(owner, jobId, action.id()));
    }

    private record RegistrationMethod(Object module, Method method, RegistrationPhase phase, int moduleIndex) {
    }
}