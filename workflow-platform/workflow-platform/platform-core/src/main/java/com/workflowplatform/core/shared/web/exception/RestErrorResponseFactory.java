package com.workflowplatform.core.shared.web.exception;

import com.workflowplatform.core.shared.context.CorrelationContextPort;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.ErrorDetail;
import com.workflowplatform.core.shared.web.ResponseMeta;
import java.util.Objects;
import java.util.UUID;

public final class RestErrorResponseFactory {

  private final CorrelationContextPort correlationContext;
  private final ClockPort clock;

  public RestErrorResponseFactory(
      CorrelationContextPort correlationContext, ClockPort clock) {
    this.correlationContext = Objects.requireNonNull(correlationContext, "correlationContext");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  public ApiResponse<Void> from(BusinessException exception) {
    Objects.requireNonNull(exception, "exception");
    return response(exception.getErrorCode(), exception.getMessage(), exception.getDetails());
  }

  public ApiResponse<Void> from(ErrorCode code, String message) {
    return response(code, message, null);
  }

  public ApiResponse<Void> internalError() {
    return response(ErrorCode.INTERNAL_ERROR, "An unexpected error occurred", null);
  }

  private ApiResponse<Void> response(ErrorCode code, String message, java.util.List<?> details) {
    ErrorCode safeCode = code == null ? ErrorCode.INTERNAL_ERROR : code;
    String safeMessage = message == null || message.isBlank() ? safeCode.name() : message.trim();
    return ApiResponse.<Void>builder()
        .success(false)
        .error(
            ErrorDetail.builder()
                .code(safeCode.name())
                .message(safeMessage)
                .details(details == null ? java.util.List.of() : java.util.List.copyOf(details))
                .build())
        .meta(meta())
        .build();
  }

  private ResponseMeta meta() {
    String correlationId =
        correlationContext.findCorrelationId().orElseGet(() -> UUID.randomUUID().toString());
    return ResponseMeta.of(correlationId, clock.now());
  }
}
