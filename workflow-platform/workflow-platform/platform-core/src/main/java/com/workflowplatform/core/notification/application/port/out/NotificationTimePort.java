package com.workflowplatform.core.notification.application.port.out;

import java.time.Instant;

public interface NotificationTimePort {
    Instant now();
}
