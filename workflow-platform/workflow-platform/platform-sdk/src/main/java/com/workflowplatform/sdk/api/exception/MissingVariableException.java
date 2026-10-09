package com.workflowplatform.sdk.api.exception;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Lỗi do argument resolver throw khi biến bắt buộc bị thiếu trong job payload.
 *
 * <p>Mang metadata có cấu trúc để message fail tự sinh và log chỉ thẳng vào gốc rễ: handler method,
 * tên parameter, key biến bị thiếu, và danh sách biến thực có.
 *
 * <p>KHÔNG retry — framework tự dispatch {@code fail()} với {@code retries=0}.
 *
 * <p>Ví dụ message:
 *
 * <pre>
 * Required variable 'amount' is missing.
 *   Handler:   PaymentHandler.handle
 *   Parameter: BigDecimal amount
 *   Available: [orderId, email]
 *   Job Key:   1234567890
 * </pre>
 */
public final class MissingVariableException extends HandlerMappingException {

  private static final long serialVersionUID = 1L;

  private final String variableName;
  private final String handlerName;
  private final String parameterName;
  private final List<String> availableVariables;
  private final Long jobKey;

  public MissingVariableException(
      String variableName,
      String handlerName,
      String parameterName,
      List<String> availableVariables,
      Long jobKey,
      String message) {
    super(message);
    this.variableName = Objects.requireNonNull(variableName, "variableName must not be null");
    this.handlerName = handlerName;
    this.parameterName = parameterName;
    this.availableVariables =
        availableVariables == null
            ? Collections.emptyList()
            : Collections.unmodifiableList(availableVariables);
    this.jobKey = jobKey;
  }

  // --- Getter ---

  /** Tên biến được mong đợi nhưng bị thiếu. */
  public String getVariableName() {
    return variableName;
  }

  /** Tên đầy đủ của handler method (ví dụ "PaymentHandler.handle"), null nếu không biết. */
  public String getHandlerName() {
    return handlerName;
  }

  /** Parameter mong đợi biến đó (ví dụ "BigDecimal amount"), null nếu không biết. */
  public String getParameterName() {
    return parameterName;
  }

  /** Các biến thực có trên job (không null, có thể rỗng). */
  public List<String> getAvailableVariables() {
    return availableVariables;
  }

  /** Job key của Zeebe, null nếu exception được raise ngoài ngữ cảnh dispatch job. */
  public Long getJobKey() {
    return jobKey;
  }
}
