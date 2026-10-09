package com.workflowplatform.sdk.api.exception;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Lỗi nghiệp vụ BPMN do handler cố ý throw.
 *
 * <p>Đây KHÔNG phải là thất bại, mà là một kết quả nghiệp vụ hợp lệ mà BPMN đã thiết kế sẵn để xử
 * lý qua Error Boundary Event: thẻ bị từ chối, số dư không đủ, KYC fail...
 *
 * <p>Khi handler throw exception này, SDK tự dispatch {@code throwBpmnError(errorCode, message,
 * variables)} sang Platform, Platform chuyển thành Zeebe {@code ThrowErrorCommand}. Engine sẽ đưa
 * token đi theo nhánh error boundary tương ứng thay vì coi job là thất bại.
 *
 * <p>Lưu ý: {@code errorCode} PHẢI khớp với error đã khai báo trong BPMN đã deploy. Platform từ
 * chối các code lạ để tránh handler tạo ra luồng đi ngoài mô hình (BR-019).
 *
 * <p>Cố ý KHÔNG extend {@link PlatformException} để một {@code catch (PlatformException)} chung
 * không vô tình nuốt mất lỗi nghiệp vụ.
 */
public final class BpmnErrorException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private final String errorCode;
  private final Map<String, Object> variables;

  // --- Constructor ---

  public BpmnErrorException(String errorCode, String message) {
    this(errorCode, message, null);
  }

  public BpmnErrorException(String errorCode, String message, Map<String, Object> variables) {
    super(message);
    this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    this.variables =
        variables == null ? Collections.emptyMap() : Collections.unmodifiableMap(variables);
  }

  // --- Getter ---

  /** Mã lỗi BPMN (không null). */
  public String getErrorCode() {
    return errorCode;
  }

  /** Biến gắn kèm error event (không null, có thể rỗng, immutable). */
  public Map<String, Object> getVariables() {
    return variables;
  }

  @Override
  public String toString() {
    return "BpmnErrorException[errorCode="
        + errorCode
        + ", message="
        + getMessage()
        + ", variableCount="
        + variables.size()
        + "]";
  }
}
