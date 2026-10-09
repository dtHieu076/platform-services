package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.annotation.Variables;
import com.workflowplatform.sdk.api.exception.MissingVariableException;
import com.workflowplatform.sdk.api.exception.VariableTypeException;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.transport.POJOValidator;
import com.workflowplatform.sdk.api.transport.VariableConverter;
import java.lang.reflect.Parameter;
import java.util.Map;
import java.util.Objects;

/**
 * Xử lý @Variables T pojo. Deserialize map (hoặc sub-path) thành POJO. Nếu parameter có @Valid + có
 * POJOValidator → validate.
 */
public final class VariablesResolver implements ArgumentResolver {

  private final VariableConverter converter;
  private final POJOValidator validator;

  public VariablesResolver(VariableConverter converter) {
    this(converter, null);
  }

  public VariablesResolver(VariableConverter converter, POJOValidator validator) {
    this.converter = Objects.requireNonNull(converter, "converter must not be null");
    this.validator = validator;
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

    // Xác định nguồn dữ liệu: toàn bộ map biến, hoặc 1 key top-level.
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
              "Required @Variables path '"
                  + path
                  + "' is missing on job "
                  + job.getJobKey().asLong()
                  + ". Top-level keys: "
                  + job.getVariables().keySet());
        }
        return null;
      }
      // Path phải trỏ vào object lồng nhau, không được là scalar.
      if (!(source instanceof Map)) {
        throw new VariableTypeException(
            path,
            source,
            Map.class,
            /* handlerName */ null,
            job.getJobKey().asLong(),
            "@Variables path '"
                + path
                + "' resolved to a non-object value "
                + "(type: "
                + source.getClass().getSimpleName()
                + "); expected a nested object to deserialize into "
                + targetType.getSimpleName(),
            null);
      }
    }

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
              + " into "
              + targetType.getSimpleName()
              + " on job "
              + job.getJobKey().asLong(),
          ex);
    }

    // Validate nếu parameter có @Valid và có validator.
    if (validator != null && result != null && isValidRequested(parameter)) {
      validator.validate(result, /* handlerName */ null, job.getJobKey().asLong());
    }

    return result;
  }

  /** Kiểm tra parameter có @Valid (hỗ trợ cả jakarta và javax để tương thích Spring cũ). */
  private boolean isValidRequested(Parameter parameter) {
    for (var ann : parameter.getAnnotations()) {
      String name = ann.annotationType().getName();
      if ("jakarta.validation.Valid".equals(name) || "javax.validation.Valid".equals(name)) {
        return true;
      }
    }
    return false;
  }
}
