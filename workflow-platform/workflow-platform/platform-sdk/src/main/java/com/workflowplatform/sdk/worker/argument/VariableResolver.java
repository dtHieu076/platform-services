package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.annotation.Variable;
import com.workflowplatform.sdk.api.exception.MissingVariableException;
import com.workflowplatform.sdk.api.exception.VariableTypeException;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.transport.VariableConverter;
import java.lang.reflect.Parameter;
import java.util.Objects;

/**
 * Xử lý @Variable("x") T param. Nếu biến có → coerce. Nếu không → dùng defaultValue hoặc throw
 * MissingVariableException.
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

    if (job.hasVariable(key)) {
      Object raw = job.getVariables().get(key);
      if (raw == null) {
        return handleMissing(ann, key, targetType, job);
      }
      return coerce(key, raw, targetType, job);
    }

    return handleMissing(ann, key, targetType, job);
  }

  // --- Nội bộ ---

  private Object handleMissing(Variable ann, String key, Class<?> targetType, Job job) {
    String defaultValue = ann.defaultValue();
    if (!defaultValue.isEmpty()) {
      try {
        return converter.convertValue(defaultValue, targetType);
      } catch (RuntimeException ex) {
        throw new VariableTypeException(
            key,
            defaultValue,
            targetType,
            /* handlerName */ null,
            job.getJobKey().asLong(),
            "Cannot coerce @Variable defaultValue '"
                + defaultValue
                + "' to "
                + targetType.getSimpleName()
                + " for key '"
                + key
                + "'",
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
          "Required @Variable '"
              + key
              + "' is missing on job "
              + job.getJobKey().asLong()
              + ". Available: "
              + job.getVariables().keySet());
    }

    return null;
  }

  private Object coerce(String key, Object raw, Class<?> targetType, Job job) {
    // Đường nhanh: đã đúng kiểu.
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
          "Cannot convert @Variable '"
              + key
              + "' to "
              + targetType.getSimpleName()
              + " on job "
              + job.getJobKey().asLong(),
          ex);
    }
  }
}
