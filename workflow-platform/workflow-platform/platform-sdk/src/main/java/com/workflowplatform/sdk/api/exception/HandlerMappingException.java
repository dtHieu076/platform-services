package com.workflowplatform.sdk.api.exception;

/**
 * Base class cho lỗi khi SDK không resolve được argument của handler method trước khi gọi handler
 *
 * <p>Mọi lỗi mapping đều có chung các đặc điểm: fail-fast (handler KHÔNG bao giờ được gọi); không
 * retry (framework tự dispatch {@code fail()} với {@code retries=0} vì retry sẽ luôn cho cùng lỗi);
 * và message phải đủ ngữ cảnh để operator/developer sửa được gốc rễ (tên handler, tên parameter,
 * giá trị nhận được, kiểu mong đợi...).
 *
 * <p>Cố ý để abstract — luôn throw subclass cụ thể ({@link MissingVariableException}, {@link
 * VariableTypeException}, {@link VariableValidationException}) để caller bắt theo đúng loại.
 */
public abstract class HandlerMappingException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  // --- Constructor ---

  protected HandlerMappingException(String message) {
    super(message);
  }

  protected HandlerMappingException(String message, Throwable cause) {
    super(message, cause);
  }
}
