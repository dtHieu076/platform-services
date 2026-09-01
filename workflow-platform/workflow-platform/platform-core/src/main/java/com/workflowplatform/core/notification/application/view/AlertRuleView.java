package com.workflowplatform.core.notification.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AlertRuleView(UUID id, String name, String metricType, String comparisonOperator, Double thresholdValue,
        Integer windowMinutes, List<UUID> notificationChannelIds, Boolean enabled, Instant createdAt) {
    public AlertRuleView {
        notificationChannelIds = notificationChannelIds == null ? List.of() : List.copyOf(notificationChannelIds);
    }
}
