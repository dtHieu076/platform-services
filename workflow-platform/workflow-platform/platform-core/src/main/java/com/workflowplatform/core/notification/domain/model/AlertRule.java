package com.workflowplatform.core.notification.domain.model;

import com.workflowplatform.core.notification.domain.valueobject.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AlertRule(
        AlertRuleId id,
        UUID environmentId,
        String name,
        AlertMetricType metricType,
        AlertComparisonOperator comparisonOperator,
        AlertThreshold threshold,
        AlertWindow window,
        UUID ownerTeamId,
        NotificationChannelId notificationChannelId,
        Map<String, Object> extraFilters,
        boolean enabled,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt) {
    public AlertRule {
        extraFilters = extraFilters == null ? Map.of() : Map.copyOf(extraFilters);
    }
}
