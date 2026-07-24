package com.workflowplatform.core.common.exception;

import com.workflowplatform.core.common.response.ApiResponse;
import io.grpc.StatusRuntimeException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Single place that translates every exception type raised anywhere in
 * platform-core into the standard {@link ApiResponse} error envelope
 * (see API spec section 1.3). No controller should ever catch exceptions
 * itself â€” let them propagate here.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

        // --- XỬ LÝ LỖI FILE UPLOAD QUÁ DUNG LƯỢNG (FIX TC-001-06) ---
        @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
        public ResponseEntity<ApiResponse<Void>> handleMaxUploadSizeExceeded(
                        org.springframework.web.multipart.MaxUploadSizeExceededException ex,
                        HttpServletRequest request) {
                log.warn("MaxUploadSizeExceededException on {} {}: {}",
                                request.getMethod(), request.getRequestURI(), ex.getMessage());

                ApiResponse<Void> body = ApiResponse.error(
                                ErrorCode.VALIDATION_ERROR.name(),
                                "Dung lượng tệp tải lên vượt quá giới hạn cho phép (Tối đa 10MB)",
                                List.of());

                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(body);
        }

        /**
         * Handles known business rule violations thrown deliberately by the
         * service layer (ErrorCode already carries the correct HTTP status).
         */
        @ExceptionHandler(BusinessException.class)
        public ResponseEntity<ApiResponse<Void>> handleBusinessException(
                        BusinessException ex, HttpServletRequest request) {

                // Step 1: log at WARN level â€” this is an expected, handled failure
                log.warn("BusinessException [{}] on {} {}: {}",
                                ex.getErrorCode(), request.getMethod(), request.getRequestURI(), ex.getMessage());

                // Step 2: build the standard error envelope
                ApiResponse<Void> body = ApiResponse.error(
                                ex.getErrorCode().name(), ex.getMessage(), ex.getDetails());

                // Step 3: return with the HTTP status bound to the ErrorCode
                return ResponseEntity.status(ex.getErrorCode().getHttpStatus()).body(body);
        }

        /**
         * Handles @Valid request body validation failures â€” maps every field
         * error into the error.details array.
         */
        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiResponse<Void>> handleValidationException(
                        MethodArgumentNotValidException ex) {

                // Step 1: collect all field errors into a readable list
                List<Object> details = ex.getBindingResult().getFieldErrors().stream()
                                .map(this::formatFieldError)
                                .collect(Collectors.toList());

                // Step 2: wrap and return 400
                ApiResponse<Void> body = ApiResponse.error(
                                ErrorCode.VALIDATION_ERROR.name(), "Request validation failed", details);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }

        /**
         * Handles Spring Security authorization failures raised outside the
         * normal filter chain (e.g. method-level @PreAuthorize).
         */
        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
                ApiResponse<Void> body = ApiResponse.error(
                                ErrorCode.ACCESS_DENIED.name(), "You do not have permission to perform this action",
                                List.of());
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
        }

        /**
         * Handles gRPC failures raised while calling Zeebe through
         * ZeebeCommandService. Maps common Zeebe gRPC status codes to
         * platform ErrorCodes; falls back to ENGINE_UNAVAILABLE otherwise.
         */
        @ExceptionHandler(StatusRuntimeException.class)
        public ResponseEntity<ApiResponse<Void>> handleZeebeGrpcException(StatusRuntimeException ex) {

                // Step 1: map gRPC status code to a platform ErrorCode
                ErrorCode errorCode = switch (ex.getStatus().getCode()) {
                        case NOT_FOUND -> ErrorCode.JOB_NOT_FOUND;
                        case FAILED_PRECONDITION -> ErrorCode.JOB_DEADLINE_EXCEEDED;
                        case UNAVAILABLE, DEADLINE_EXCEEDED -> ErrorCode.ENGINE_UNAVAILABLE;
                        default -> ErrorCode.ENGINE_UNAVAILABLE;
                };

                // Step 2: log with full gRPC status detail for operability
                log.error("Zeebe gRPC call failed [{}]: {}", ex.getStatus().getCode(), ex.getStatus().getDescription());

                // Step 3: return mapped response
                ApiResponse<Void> body = ApiResponse.error(
                                errorCode.name(),
                                ex.getStatus().getDescription() != null ? ex.getStatus().getDescription()
                                                : "Zeebe engine call failed",
                                List.of());
                return ResponseEntity.status(errorCode.getHttpStatus()).body(body);
        }

        /**
         * Last-resort catch-all â€” never leak internal stack traces to clients.
         */
        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(
                        Exception ex, HttpServletRequest request) {

                // Step 1: log full stack trace â€” this is an unexpected failure
                log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);

                // Step 2: return a generic 500 without exposing internals
                ApiResponse<Void> body = ApiResponse.error(
                                ErrorCode.INTERNAL_ERROR.name(), "An unexpected error occurred", List.of());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }

        private String formatFieldError(FieldError fieldError) {
                return fieldError.getField() + ": " + fieldError.getDefaultMessage();
        }
}
