package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.annotation.Variables;
import com.workflowplatform.sdk.api.Job;
import com.workflowplatform.sdk.api.POJOValidator;
import com.workflowplatform.sdk.api.VariableConverter;
import com.workflowplatform.sdk.api.exception.MissingVariableException;
import com.workflowplatform.sdk.api.exception.VariableTypeException;

import java.lang.reflect.Parameter;
import java.util.Map;
import java.util.Objects;

/**
 * Resolves parameters annotated with {@link Variables} (US-062).
 *
 * <p>
 * Deserializes either the entire Job variable map, or a single
 * top-level key from it, into the parameter's declared POJO type using
 * the shared {@link VariableConverter}.
 */
public final class VariablesResolver implements ArgumentResolver {

    private final VariableConverter converter;
    private final POJOValidator validator; // NEW: nullable

    // NEW: Constructor cũ — không thay đổi behavior
    public VariablesResolver(VariableConverter converter) {
        this(converter, null);
    }

    // NEW: overload với validator
    public VariablesResolver(VariableConverter converter, POJOValidator validator) {
        this.converter = Objects.requireNonNull(converter, "converter must not be null");
        this.validator = validator; // may be null
    }

    @Override
    public boolean supports(Parameter parameter) {
        return parameter.isAnnotationPresent(Variables.class);
    }

    @Override
    public Object resolve(Parameter parameter, Job job) {
        Variables ann = parameter.getAnnotation(Variables.class);
        String path = ann.path();
        Class<?> targetType = parameter.getType();

        // Determine the source map to deserialize from.
        Object source;
        if (path.isEmpty()) {
            source = job.getVariables();
        } else {
            source = job.getVariables().get(path);
            if (source == null) {
                if (ann.required()) {
                    throw new MissingVariableException(
                            path,
                            /* handlerName */ null,
                            /* parameterName */ path,
                            job.getVariables().keySet().stream().toList(),
                            job.getJobKey().asLong(),
                            "Required @Variables path '" + path + "' is missing on job "
                                    + job.getJobKey().asLong()
                                    + ". Top-level keys: " + job.getVariables().keySet());
                }
                return null;
            }
            // Sanity check — path must point at a nested object, not a scalar.
            if (!(source instanceof Map)) {
                throw new VariableTypeException(
                        path,
                        source,
                        Map.class,
                        /* handlerName */ null,
                        job.getJobKey().asLong(),
                        "@Variables path '" + path + "' resolved to a non-object value "
                                + "(type: " + source.getClass().getSimpleName()
                                + "); expected a nested object to deserialize into "
                                + targetType.getSimpleName(),
                        null);
            }
        }

        // NEW: Thay thế khối try-catch cũ bằng logic có gọi validator
        Object result;
        try {
            result = converter.convertValue(source, targetType);
        } catch (RuntimeException ex) {
            throw new VariableTypeException(
                    path.isEmpty() ? "<root>" : path,
                    source,
                    targetType,
                    /* handlerName */ null,
                    job.getJobKey().asLong(),
                    "Cannot deserialize @Variables"
                            + (path.isEmpty() ? "" : " path '" + path + "'")
                            + " into " + targetType.getSimpleName() + " on job "
                            + job.getJobKey().asLong(),
                    ex);
        }

        // NEW: optionally validate
        if (validator != null && result != null && isValidRequested(parameter)) {
            validator.validate(result, /* handlerName */ null, job.getJobKey().asLong());
        }

        return result;
    }

    // NEW: Thêm helper method để kiểm tra annotation @Valid
    private boolean isValidRequested(Parameter parameter) {
        // Support both Jakarta @Valid and its javax predecessor if the
        // consumer is running an older Spring stack.
        for (var ann : parameter.getAnnotations()) {
            String name = ann.annotationType().getName();
            if ("jakarta.validation.Valid".equals(name)
                    || "javax.validation.Valid".equals(name)) {
                return true;
            }
        }
        return false;
    }
}