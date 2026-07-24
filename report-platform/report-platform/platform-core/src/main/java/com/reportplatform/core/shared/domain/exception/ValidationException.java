package com.reportplatform.core.shared.domain.exception;

/**
 * Marker interface — mọi exception "dữ liệu đầu vào không hợp lệ theo rule nghiệp vụ"
 * implements interface này. Khác với @Valid ở Controller (validation cấu trúc).
 * GlobalExceptionHandler map → HTTP 400.
 */
public interface ValidationException {
    String errorCode();
}
