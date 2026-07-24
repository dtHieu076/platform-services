package com.reportplatform.core.shared.domain.exception;

/**
 * Marker interface — mọi exception "xung đột trạng thái/dữ liệu" implements interface này.
 * GlobalExceptionHandler map → HTTP 409.
 *
 * <p>Ví dụ: DuplicateTenantCode, InvalidStatusTransition.
 */
public interface ConflictException {
    String errorCode();
}
