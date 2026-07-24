package com.reportplatform.core.shared.domain.exception;

/**
 * Marker interface — mọi exception "không đủ quyền" implements interface này.
 * GlobalExceptionHandler map → HTTP 403.
 */
public interface ForbiddenException {
    String errorCode();
}
