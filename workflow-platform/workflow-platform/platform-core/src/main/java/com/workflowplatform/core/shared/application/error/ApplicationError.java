package com.workflowplatform.core.shared.application.error;

import java.util.List;
import java.util.Objects;

public record ApplicationError(ErrorCode code, String message, List<?> details) {
    public ApplicationError {
        code = code == null ? ErrorCode.INTERNAL_ERROR : code;
        message = normalizeMessage(message, code.name());
        details = details == null ? List.of() : List.copyOf(details);
    }

    public static ApplicationError of(ErrorCode code, String message) {
        return new ApplicationError(code, message, List.of());
    }

    private static String normalizeMessage(String value, String fallback) {
        Objects.requireNonNull(fallback, "fallback");
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
