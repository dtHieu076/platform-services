package com.workflowplatform.core.common.exception;

import lombok.Getter;

import java.util.List;

/**
 * Unchecked exception representing a known business rule violation.
 * Every service layer throws this instead of raw RuntimeException so that
 * {@link GlobalExceptionHandler} can map it to the standard error envelope.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final List<Object> details;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.name());
        this.errorCode = errorCode;
        this.details = List.of();
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.details = List.of();
    }

    public BusinessException(ErrorCode errorCode, String message, List<Object> details) {
        super(message);
        this.errorCode = errorCode;
        this.details = details == null ? List.of() : details;
    }

    public static BusinessException of(ErrorCode errorCode) {
        return new BusinessException(errorCode);
    }

    public static BusinessException of(ErrorCode errorCode, String message) {
        return new BusinessException(errorCode, message);
    }
}
