package com.workflowplatform.core.notification.application.view;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AlertNotificationView(UUID id, UUID alertRuleId, Map<String, Object> payload, Instant triggeredAt) {
    public AlertNotificationView { payload = payload == null ? Map.of() : Map.copyOf(payload); }
}
