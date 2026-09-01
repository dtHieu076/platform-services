package com.workflowplatform.core.notification.domain.valueobject;

public record AlertWindow(Integer minutes) {
    public AlertWindow {
        if (minutes == null || minutes <= 0) {
            throw new IllegalArgumentException("windowMinutes must be positive");
        }
    }
    public static AlertWindow of(Integer minutes) { return new AlertWindow(minutes); }
}
