package com.workflowplatform.core.notification.application.port.out;

public interface NotificationSigningPort {
    String sign(String payload, String secret);
}
