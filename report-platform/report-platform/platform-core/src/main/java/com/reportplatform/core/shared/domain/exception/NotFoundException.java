package com.reportplatform.core.shared.domain.exception;

/**
 * Marker interface — mọi exception "không tìm thấy" trong domain implements interface này.
 * GlobalExceptionHandler map → HTTP 404.
 *
 * <p>Ví dụ: {@code TenantNotFoundException extends RuntimeException implements NotFoundException}.
 */
public interface NotFoundException {
    String errorCode();
}
