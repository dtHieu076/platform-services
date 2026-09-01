package com.workflowplatform.core.shared.application.error;

public record ValidationError(String field, String message, Object rejectedValue) {
    public ValidationError {
        field = field == null || field.isBlank() ? "request" : field.trim();
        message = message == null || message.isBlank() ? "Invalid value" : message.trim();
    }

    public static ValidationError of(String field, String message, Object rejectedValue) {
        return new ValidationError(field, message, rejectedValue);
    }
}
