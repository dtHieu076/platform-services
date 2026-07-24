package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.annotation.Variable;
import com.workflowplatform.sdk.api.Job;
import com.workflowplatform.sdk.api.VariableConverter;
import com.workflowplatform.sdk.api.exception.MissingVariableException;
import com.workflowplatform.sdk.api.exception.VariableTypeException;

import java.lang.reflect.Parameter;
import java.util.Objects;

/**
 * Resolves parameters annotated with {@link Variable} (US-061).
 *
 * <p>
 * Delegates the actual value coercion to the SDK's shared
 * {@link VariableConverter} so scalar type coercion is consistent with
 * {@link Job#getVariableRequired(String, Class)} (they must never
 * disagree — the whole point of the annotation is developer
 * convenience, not different semantics).
 */
public final class VariableResolver implements ArgumentResolver {

    private final VariableConverter converter;

    public VariableResolver(VariableConverter converter) {
        this.converter = Objects.requireNonNull(converter, "converter must not be null");
    }

    @Override
    public boolean supports(Parameter parameter) {
        return parameter.isAnnotationPresent(Variable.class);
    }

    @Override
    public Object resolve(Parameter parameter, Job job) {
        Variable ann = parameter.getAnnotation(Variable.class);
        String key = ann.value();
        Class<?> targetType = parameter.getType();

        // Case 1: variable present on the job → coerce and return.
        if (job.hasVariable(key)) {
            Object raw = job.getVariables().get(key);
            if (raw == null) {
                return handleMissing(ann, key, targetType, job);
            }
            return coerce(key, raw, targetType, job);
        }

        // Case 2: variable absent → apply default / required policy.
        return handleMissing(ann, key, targetType, job);
    }

    private Object handleMissing(Variable ann, String key, Class<?> targetType, Job job) {
        String defaultValue = ann.defaultValue();
        if (!defaultValue.isEmpty()) {
            // Coerce the default string into the target type.
            try {
                return converter.convertValue(defaultValue, targetType);
            } catch (RuntimeException ex) {
                throw new VariableTypeException(
                        key,
                        defaultValue,
                        targetType,
                        /* handlerName */ null,
                        job.getJobKey().asLong(),
                        "Cannot coerce @Variable defaultValue '" + defaultValue
                                + "' to " + targetType.getSimpleName() + " for key '" + key + "'",
                        ex);
            }
        }
        if (ann.required()) {
            throw new MissingVariableException(
                    key,
                    /* handlerName */ null,
                    /* parameterName */ key,
                    job.getVariables().keySet().stream().toList(),
                    job.getJobKey().asLong(),
                    "Required @Variable '" + key + "' is missing on job "
                            + job.getJobKey().asLong()
                            + ". Available: " + job.getVariables().keySet());
        }
        // Not required, no default → null for reference types, primitive
        // default via boxing conversion (accept parameter primitive types
        // would already have been coerced from a default; here they'd
        // be a signature bug we surface at invocation time).
        return null;
    }

    private Object coerce(String key, Object raw, Class<?> targetType, Job job) {
        // Fast path: already the right type.
        if (targetType.isInstance(raw)) {
            return raw;
        }
        try {
            return converter.convertValue(raw, targetType);
        } catch (RuntimeException ex) {
            throw new VariableTypeException(
                    key,
                    raw,
                    targetType,
                    /* handlerName */ null,
                    job.getJobKey().asLong(),
                    "Cannot convert @Variable '" + key + "' to "
                            + targetType.getSimpleName() + " on job "
                            + job.getJobKey().asLong(),
                    ex);
        }
    }
}