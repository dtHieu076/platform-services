package com.reportplatform.core.shared.domain.exception;

/**
 * Marker interface — mọi exception "chưa xác thực" implements interface này.
 * GlobalExceptionHandler map → HTTP 401.
 */
public interface UnauthorizedException {
    String errorCode();
}
