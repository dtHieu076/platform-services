package com.workflowplatform.core.shared.application.error;

import java.util.List;

public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final List<?> details;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, null, List.of());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode, message, List.of());
    }

    public BusinessException(ErrorCode errorCode, String message, List<?> details) {
        super(message(errorCode, message));
        this.errorCode = errorCode == null ? ErrorCode.INTERNAL_ERROR : errorCode;
        this.details = details == null ? List.of() : List.copyOf(details);
    }

    public static BusinessException of(ErrorCode errorCode) {
        return new BusinessException(errorCode);
    }

    public static BusinessException of(ErrorCode errorCode, String message) {
        return new BusinessException(errorCode, message);
    }

    public static BusinessException of(ErrorCode errorCode, String message, List<?> details) {
        return new BusinessException(errorCode, message, details);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public List<?> getDetails() {
        return details;
    }

    public ApplicationError toApplicationError() {
        return new ApplicationError(errorCode, getMessage(), details);
    }

    private static String message(ErrorCode code, String message) {
        ErrorCode safeCode = code == null ? ErrorCode.INTERNAL_ERROR : code;
        return message == null || message.isBlank() ? safeCode.name() : message.trim();
    }
}
