package com.workflowplatform.core.notification.application.port.out;

public interface NotificationTokenGeneratorPort {
    String generateSecret(int length);
}
