package com.workflowplatform.core.shared.interfaces.rest.exception;

import java.util.Objects;
import java.util.UUID;

import com.workflowplatform.core.shared.application.context.CorrelationContextPort;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.shared.interfaces.rest.response.ErrorDetail;
import com.workflowplatform.core.shared.interfaces.rest.response.ResponseMeta;

public final class RestErrorResponseFactory {
    private final CorrelationContextPort correlationContext;
    private final ClockPort clock;

    public RestErrorResponseFactory(CorrelationContextPort correlationContext, ClockPort clock) {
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
                .error(ErrorDetail.builder()
                        .code(safeCode.name())
                        .message(safeMessage)
                        .details(details == null ? java.util.List.of() : java.util.List.copyOf(details))
                        .build())
                .meta(meta())
                .build();
    }

    private ResponseMeta meta() {
        String correlationId = correlationContext.findCorrelationId()
                .orElseGet(() -> UUID.randomUUID().toString());
        return ResponseMeta.of(correlationId, clock.now());
    }
}
