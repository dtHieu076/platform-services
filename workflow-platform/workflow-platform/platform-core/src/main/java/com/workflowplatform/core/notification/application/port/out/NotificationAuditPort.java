package com.workflowplatform.core.notification.application.port.out;

import java.util.Map;
import java.util.UUID;

public interface NotificationAuditPort {
    void record(UUID environmentId, String action, String resourceType, String resourceId, Map<String, Object> details);
}
