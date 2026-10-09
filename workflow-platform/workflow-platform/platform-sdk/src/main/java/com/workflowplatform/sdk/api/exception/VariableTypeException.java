package com.workflowplatform.sdk.api.exception;

import java.util.Objects;

/**
 * Lỗi do argument resolver throw khi biến có trên job nhưng không convert được sang kiểu mà handler
 * parameter mong đợi.
 *
 * <p>Nguyên nhân thường gặp: giá trị String ở chỗ cần số (ví dụ "abc" → BigDecimal); enum không
 * khớp hằng nào đã khai báo; shape JSON không khớp POJO đích.
 *
 * <p>KHÔNG retry — framework tự dispatch {@code fail()} với {@code retries=0}.
 *
 * <p>Ví dụ message:
 *
 * <pre>
 * Cannot convert variable 'amount' to BigDecimal.
 *   Handler:  PaymentHandler.handle
 *   Received: 'abc' (type: String)
 *   Expected: BigDecimal (numeric value, e.g., 100.50)
 *   Job Key:  1234567890
 * </pre>
 */
public final class VariableTypeException extends HandlerMappingException {

  private static final long serialVersionUID = 1L;

  private final String variableName;
  private final Object receivedValue;
  private final Class<?> expectedType;
  private final String handlerName;
  private final Long jobKey;

  public VariableTypeException(
      String variableName,
      Object receivedValue,
      Class<?> expectedType,
      String handlerName,
      Long jobKey,
      String message,
      Throwable cause) {
    super(message, cause);
    this.variableName = Objects.requireNonNull(variableName, "variableName must not be null");
    this.receivedValue = receivedValue;
    this.expectedType = Objects.requireNonNull(expectedType, "expectedType must not be null");
    this.handlerName = handlerName;
    this.jobKey = jobKey;
  }

  // --- Getter ---

  /** Tên biến bị convert lỗi. */
  public String getVariableName() {
    return variableName;
  }

  /** Giá trị thô nhận được (có thể null). */
  public Object getReceivedValue() {
    return receivedValue;
  }

  /** Tên class của giá trị nhận được, "null" nếu giá trị là null. */
  public String getReceivedTypeName() {
    return receivedValue == null ? "null" : receivedValue.getClass().getName();
  }

  /** Kiểu mà handler mong đợi. */
  public Class<?> getExpectedType() {
    return expectedType;
  }

  /** Tên đầy đủ của handler method, null nếu không biết. */
  public String getHandlerName() {
    return handlerName;
  }

  /** Job key của Zeebe, null nếu exception được raise ngoài ngữ cảnh dispatch job. */
  public Long getJobKey() {
    return jobKey;
  }
}
