package com.workflowplatform.core.processinstance.domain.valueobject;

public record ConfirmationFlag(boolean value) {
    public void requireConfirmed() { if (!value) throw new IllegalArgumentException("confirmation required"); }
    public static ConfirmationFlag of(Boolean value) { return new ConfirmationFlag(Boolean.TRUE.equals(value)); }
}
