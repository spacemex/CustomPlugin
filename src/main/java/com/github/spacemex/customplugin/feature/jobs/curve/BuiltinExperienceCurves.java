package com.github.spacemex.customplugin.feature.jobs.curve;

import com.github.spacemex.customplugin.api.jobs.registration.JobRegistrar;
import com.github.spacemex.customplugin.api.jobs.registration.RegisterComponent;
import com.github.spacemex.customplugin.api.jobs.registration.RegistrationPhase;
import org.bukkit.NamespacedKey;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class BuiltinExperienceCurves {

    @RegisterComponent(RegistrationPhase.CURVE)
    public void registerConstant(JobRegistrar registrar) {
        registrar.curve(id("constant"), (maxLevel, parameters) -> {
            validateFields(parameters, Set.of("base"));
            long base = requirePositiveLong(parameters.get("base"));
            return level -> base;
        });
    }

    @RegisterComponent(RegistrationPhase.CURVE)
    public void registerLinear(JobRegistrar registrar) {
        registrar.curve(id("linear"), (maxLevel, parameters) -> {
            validateFields(parameters, Set.of("base"));
            long base = requirePositiveLong(parameters.get("base"));
            return level -> Math.multiplyExact(base, level);
        });
    }

    @RegisterComponent(RegistrationPhase.CURVE)
    public void registerQuadratic(JobRegistrar registrar) {
        registrar.curve(id("quadratic"), (maxLevel, parameters) -> {
            validateFields(parameters, Set.of("base"));
            long base = requirePositiveLong(parameters.get("base"));
            return level -> {
                long squared = Math.multiplyExact((long) level, level);
                return Math.multiplyExact(base, squared);
            };
        });
    }

    @RegisterComponent(RegistrationPhase.CURVE)
    public void registerExponential(JobRegistrar registrar) {
        registrar.curve(id("exponential"), (maxLevel, parameters) -> {
            validateFields(parameters, Set.of("base", "growth"));
            long base = requirePositiveLong(parameters.get("base"));
            BigDecimal growth = requireDecimal(parameters.get("growth"));

            if (growth.compareTo(BigDecimal.ONE) < 0) {
                throw new IllegalArgumentException("Growth must be at least 1.0");
            }

            return level -> {
                BigDecimal required = BigDecimal.valueOf(base)
                        .multiply(growth.pow(level - 1, MathContext.DECIMAL128), MathContext.DECIMAL128);
                return required.setScale(0, RoundingMode.CEILING).longValueExact();
            };
        });
    }

    @RegisterComponent(RegistrationPhase.CURVE)
    public void registerCustomTable(JobRegistrar registrar) {
        registrar.curve(id("custom_table"), (maxLevel, parameters) -> {
            validateFields(parameters, Set.of("requirements"));
            Object value = parameters.get("requirements");

            if (!(value instanceof List<?> entries)) {
                throw new IllegalArgumentException("Expected a list of XP requirements");
            }

            if (entries.size() != maxLevel - 1) {
                throw new IllegalArgumentException("Expected " + (maxLevel - 1) + " XP requirements, received " + entries.size());
            }

            long[] requirements = new long[entries.size()];

            for (int i = 0; i < entries.size(); i++) {
                requirements[i] = requirePositiveLong(entries.get(i));
            }

            return level -> requirements[level - 1];
        });
    }

    private static NamespacedKey id(String path) {
        return new NamespacedKey(PLUGIN_ID, path);
    }

    private static long requirePositiveLong(Object value) {
        long result;

        try {
            result = requireDecimal(value).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Expected a whole number: " + value, e);
        }

        if (result <= 0) {
            throw new IllegalArgumentException("Expected a positive number: " + value);
        }

        return result;
    }

    private static BigDecimal requireDecimal(Object value) {
        if (!(value instanceof Number) && !(value instanceof String)) {
            throw new IllegalArgumentException("Expected a numeric value: " + value);
        }

        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid numeric value: " + value, e);
        }
    }

    private static void validateFields(Map<String, Object> parameters, Set<String> allowed) {
        for (String key : parameters.keySet()) {
            if (!allowed.contains(key)) {
                throw new IllegalArgumentException("Unknown curve property: " + key);
            }
        }
    }
}