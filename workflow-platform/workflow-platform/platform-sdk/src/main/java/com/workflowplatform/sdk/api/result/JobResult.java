package com.workflowplatform.sdk.api.result;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

public abstract class JobResult {

  protected JobResult() {}

  // --- Factory cho thành công ---

  public static CompleteResult complete() {
    return new CompleteResult(null);
  }

  public static CompleteResult complete(Map<String, Object> variables) {
    return new CompleteResult(variables);
  }

  // --- Factory cho lỗi kỹ thuật (có thể retry) ---

  public static FailResult fail(String errorMessage) {
    return new FailResult(errorMessage, null, null);
  }

  public static FailResult fail(String errorMessage, String errorDetails) {
    return new FailResult(errorMessage, errorDetails, null);
  }

  // --- Factory cho lỗi nghiệp vụ (BPMN route sang nhánh khác) ---

  public static BpmnErrorResult bpmnError(String errorCode, String errorMessage) {
    return new BpmnErrorResult(errorCode, errorMessage, null);
  }

  // --- Helper ---

  /** Copy map thành immutable, null/rỗng trả về map rỗng. */
  protected static Map<String, Object> freezeVariables(Map<String, Object> variables) {
    if (variables == null || variables.isEmpty()) {
      return Map.of();
    }
    return Map.copyOf(variables);
  }

  /** Chặn backoff âm, trả nguyên giá trị để tiện chain. */
  protected static Duration validateBackoff(Duration backoff) {
    if (backoff != null && backoff.isNegative()) {
      throw new IllegalArgumentException("retryBackoff must not be negative, got: " + backoff);
    }
    return backoff;
  }

  /** Null-check kèm tên field để message lỗi rõ ràng. */
  protected static <T> T requireNonNull(T value, String name) {
    return Objects.requireNonNull(value, name + " must not be null");
  }
}
