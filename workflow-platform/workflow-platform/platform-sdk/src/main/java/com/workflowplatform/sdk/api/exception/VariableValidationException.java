package com.workflowplatform.sdk.api.exception;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Lỗi do argument resolver throw khi parameter {@code @Variables} POJO fail Jakarta Bean Validation
 *
 * <p>Chỉ raise khi hội đủ: parameter có cả {@code @Variables} và {@code @Valid}; {@code
 * jakarta.validation-api} có trên classpath; và có implementation validator (ví dụ Hibernate
 * Validator).
 *
 * <p>KHÔNG retry — framework tự dispatch {@code fail()} với {@code
 * errorCode="HANDLER_VALIDATION_ERROR"} và {@code retries=0}.
 *
 * <p>Danh sách violation được expose dưới dạng String thuần (không phải {@code
 * ConstraintViolation}) để class này không phụ thuộc Jakarta Validation và vẫn load được khi
 * validation API vắng mặt.
 */
public final class VariableValidationException extends HandlerMappingException {

  private static final long serialVersionUID = 1L;

  private final Class<?> pojoType;
  private final List<String> violations;
  private final String handlerName;
  private final Long jobKey;

  public VariableValidationException(
      Class<?> pojoType, List<String> violations, String handlerName, Long jobKey, String message) {
    super(message);
    this.pojoType = Objects.requireNonNull(pojoType, "pojoType must not be null");
    this.violations =
        violations == null ? Collections.emptyList() : Collections.unmodifiableList(violations);
    this.handlerName = handlerName;
    this.jobKey = jobKey;
  }

  // --- Getter ---

  /** Class POJO bị fail validation. */
  public Class<?> getPojoType() {
    return pojoType;
  }

  /**
   * Mô tả các violation, format {@code "fieldName: constraint message (received: 'value')"}. Không
   * null, có thể rỗng.
   */
  public List<String> getViolations() {
    return violations;
  }

  /** Tên đầy đủ của handler method, null nếu không biết. */
  public String getHandlerName() {
    return handlerName;
  }

  /** Job key của Zeebe, null nếu exception được raise ngoài ngữ cảnh dispatch job. */
  public Long getJobKey() {
    return jobKey;
  }

  /** Số lượng violation. */
  public int getViolationCount() {
    return violations.size();
  }
}
