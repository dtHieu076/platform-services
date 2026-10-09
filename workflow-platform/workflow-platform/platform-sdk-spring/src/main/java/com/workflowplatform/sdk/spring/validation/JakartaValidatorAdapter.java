package com.workflowplatform.sdk.spring.validation;

import com.workflowplatform.sdk.api.exception.VariableValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter nối Jakarta Bean Validation với SPI POJOValidator của SDK.
 *
 * <p>Bối cảnh: SDK core trong worker/argument/VariablesResolver cần validate POJO sau khi
 * deserialize, nhưng api/ phải zero-dependency. Giải pháp: định nghĩa SPI POJOValidator trong api/,
 * còn implementation thật nằm ở spring/ — class này.
 */
public final class JakartaValidatorAdapter {

  private static final Logger LOG = LoggerFactory.getLogger(JakartaValidatorAdapter.class);

  private final Validator validator;

  public JakartaValidatorAdapter(Validator validator) {
    this.validator = Objects.requireNonNull(validator, "validator must not be null");
    LOG.debug(
        "JakartaValidatorAdapter initialized with validator {}",
        validator.getClass().getSimpleName());
  }

  /**
   * Chạy validation trên POJO. Thành công thì return im lặng; có violation thì throw {@link
   * VariableValidationException}.
   *
   * @param pojo giá trị @Variables đã deserialize
   * @param handlerName tên handler đầy đủ, dùng cho message exception
   * @param jobKey job key của Zeebe, dùng cho message exception
   */
  public void validate(Object pojo, String handlerName, Long jobKey) {
    if (pojo == null) {
      return;
    }
    Set<ConstraintViolation<Object>> violations = validator.validate(pojo);
    if (violations.isEmpty()) {
      return;
    }
    List<String> messages =
        violations.stream()
            .map(JakartaValidatorAdapter::formatViolation)
            .collect(Collectors.toList());
    throw new VariableValidationException(
        pojo.getClass(),
        messages,
        handlerName,
        jobKey,
        "Validation failed on "
            + pojo.getClass().getSimpleName()
            + " for handler "
            + (handlerName != null ? handlerName : "<unknown>")
            + " on job "
            + jobKey
            + " ("
            + violations.size()
            + " violation(s))");
  }

  // --- Nội bộ ---

  /** Format violation thành {@code "path: message (received: 'value')"} để message dễ đọc. */
  private static String formatViolation(ConstraintViolation<?> v) {
    String path = v.getPropertyPath() != null ? v.getPropertyPath().toString() : "<root>";
    Object invalidValue = v.getInvalidValue();
    String received = invalidValue == null ? "null" : "'" + invalidValue + "'";
    return path + ": " + v.getMessage() + " (received: " + received + ")";
  }
}
