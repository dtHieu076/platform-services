package com.workflowplatform.core.shared.web.exception;

import com.workflowplatform.core.shared.context.CorrelationContextPort;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.error.ValidationError;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.ErrorDetail;
import com.workflowplatform.core.shared.web.ResponseMeta;
import com.workflowplatform.core.shared.workflowengine.exception.WorkflowCommandRejectedException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private static final Set<String> SENSITIVE_FIELDS =
      Set.of(
          "password",
          "currentpassword",
          "newpassword",
          "confirmpassword",
          "token",
          "refreshtoken",
          "accesstoken",
          "apikey",
          "clientsecret",
          "secret");

  /** Error code trả về cho FE khi workflow engine từ chối command (vd BPMN invalid). */
  private static final String WORKFLOW_COMMAND_REJECTED_CODE = "WORKFLOW_COMMAND_REJECTED";

  private final CorrelationContextPort correlationContext;
  private final ClockPort clock;
  private final RestErrorResponseFactory errorResponseFactory;

  public GlobalExceptionHandler(CorrelationContextPort correlationContext, ClockPort clock) {
    this.correlationContext = correlationContext;
    this.clock = clock;
    this.errorResponseFactory = new RestErrorResponseFactory(correlationContext, clock);
  }

  // ============================================================
  // DOMAIN / VALIDATION
  // ============================================================

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException exception) {
    return ResponseEntity.status(ErrorHttpStatusMapper.toStatus(exception.getErrorCode()))
        .body(errorResponseFactory.from(exception));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiResponse<Void>> handleValidationException(
      MethodArgumentNotValidException exception) {
    List<ValidationError> details =
        exception.getBindingResult().getFieldErrors().stream()
            .map(this::toValidationError)
            .toList();
    ApiResponse<Void> body =
        ApiResponse.<Void>builder()
            .success(false)
            .error(
                ErrorDetail.builder()
                    .code(ErrorCode.VALIDATION_ERROR.name())
                    .message("Validation failed")
                    .details(details)
                    .build())
            .meta(meta())
            .build();
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
  }

  // ============================================================
  // WORKFLOW ENGINE
  // ============================================================

  /**
   * Map lỗi workflow engine từ chối command (Zeebe INVALID_ARGUMENT, RESOURCE_EXHAUSTED,...) sang
   * 422 thay vì 500. Đây là lỗi do input (BPMN sai, target không tồn tại,...) — FE cần hiển thị
   * message gốc để người dùng sửa.
   */
  @ExceptionHandler(WorkflowCommandRejectedException.class)
  public ResponseEntity<ApiResponse<Void>> handleWorkflowCommandRejected(
      WorkflowCommandRejectedException exception) {

    String correlationId = correlationContext.findCorrelationId().orElse("unavailable");
    log.warn(
        "workflow_command_rejected correlationId={} message={}",
        correlationId,
        exception.getMessage());

    ApiResponse<Void> body =
        ApiResponse.<Void>builder()
            .success(false)
            .error(
                ErrorDetail.builder()
                    .code(WORKFLOW_COMMAND_REJECTED_CODE)
                    .message(exception.getMessage())
                    .build())
            .meta(meta())
            .build();

    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(body);
  }

  // ============================================================
  // FALLBACK
  // ============================================================

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
    String correlationId = correlationContext.findCorrelationId().orElse("unavailable");
    log.error("Unhandled request failure correlationId={}", correlationId, exception);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(errorResponseFactory.internalError());
  }

  // ============================================================
  // PRIVATE HELPERS
  // ============================================================

  private ValidationError toValidationError(FieldError fieldError) {
    Object rejectedValue =
        isSensitive(fieldError.getField()) ? "[REDACTED]" : fieldError.getRejectedValue();
    return ValidationError.of(fieldError.getField(), fieldError.getDefaultMessage(), rejectedValue);
  }

  private boolean isSensitive(String field) {
    if (field == null) {
      return false;
    }
    return SENSITIVE_FIELDS.contains(
        field.replace("_", "").replace("-", "").toLowerCase(Locale.ROOT));
  }

  private ResponseMeta meta() {
    return ResponseMeta.of(
        correlationContext.findCorrelationId().orElseGet(() -> UUID.randomUUID().toString()),
        clock.now());
  }
}
