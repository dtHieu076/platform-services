package com.reportplatform.core.shared.interfaces.rest;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.exception.ForbiddenException;
import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.exception.UnauthorizedException;
import com.reportplatform.core.shared.domain.exception.ValidationException;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * Map domain exception (theo marker interface) → HTTP status.
 * §7.4 — chỉ đây được phép biết HttpStatus.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleAny(Exception ex) {
        // Ưu tiên map theo marker interface (RuntimeException + marker)
        if (ex instanceof NotFoundException nf) {
            return build(HttpStatus.NOT_FOUND, nf.errorCode(), ex.getMessage(), null);
        }
        if (ex instanceof ConflictException cf) {
            return build(HttpStatus.CONFLICT, cf.errorCode(), ex.getMessage(), null);
        }
        if (ex instanceof ForbiddenException fb) {
            return build(HttpStatus.FORBIDDEN, fb.errorCode(), ex.getMessage(), null);
        }
        if (ex instanceof UnauthorizedException un) {
            return build(HttpStatus.UNAUTHORIZED, un.errorCode(), ex.getMessage(), null);
        }
        if (ex instanceof ValidationException vl) {
            return build(HttpStatus.BAD_REQUEST, vl.errorCode(), ex.getMessage(), null);
        }
        if (ex instanceof IllegalArgumentException) {
            return build(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT", ex.getMessage(), null);
        }
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected error", null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleBeanValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(fe ->
                fieldErrors.put(fe.getField(), fe.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request payload invalid", fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", ex.getMessage(), null);
    }

    private ResponseEntity<ApiResponse<Void>> build(HttpStatus status, String code, String msg, Object details) {
        ErrorResponse err = ErrorResponse.of(code, msg, details);
        return ResponseEntity.status(status).body(ApiResponse.failed(err));
    }
}
