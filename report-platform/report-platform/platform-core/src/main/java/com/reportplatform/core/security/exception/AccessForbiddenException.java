package com.reportplatform.core.security.exception;

import com.reportplatform.core.shared.domain.exception.ForbiddenException;

/**
 * Exception cụ thể cho lỗi "không đủ quyền" ở tầng security.
 *
 * <p>Implements marker {@link ForbiddenException} của shared → được
 * {@code shared.interfaces.rest.GlobalExceptionHandler} map thẳng sang HTTP 403.
 * Thay thế cho {@code common.exception.BusinessException} (đã xoá).
 */
public class AccessForbiddenException extends RuntimeException implements ForbiddenException {

    private final String errorCode;

    public AccessForbiddenException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    @Override
    public String errorCode() {
        return errorCode;
    }
}