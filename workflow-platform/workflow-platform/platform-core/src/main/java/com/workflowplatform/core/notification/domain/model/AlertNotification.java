package com.workflowplatform.core.notification.domain.model;

import com.workflowplatform.core.notification.domain.valueobject.AlertRuleId;
import com.workflowplatform.core.notification.domain.valueobject.NotificationPayload;
import java.time.Instant;
import java.util.UUID;

public record AlertNotification(
        UUID id,
        UUID environmentId,
        AlertRuleId alertRuleId,
        NotificationPayload payload,
        Instant triggeredAt) {
}
