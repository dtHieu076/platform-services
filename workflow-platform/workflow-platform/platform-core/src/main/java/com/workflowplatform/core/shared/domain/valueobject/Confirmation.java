package com.workflowplatform.core.shared.domain.valueobject;

public record Confirmation(boolean confirmed) {
    public void requireConfirmed() {
        if (!confirmed) {
            throw new IllegalStateException("CONFIRMATION_REQUIRED");
        }
    }

    public static Confirmation of(Boolean value) {
        return new Confirmation(Boolean.TRUE.equals(value));
    }
}
