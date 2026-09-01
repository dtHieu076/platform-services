package com.workflowplatform.core.notification.application.port.out;

import java.util.UUID;

public interface NotificationEnvironmentPort {
    UUID resolve(String environment);
}
