package com.workflowplatform.core.notification.interfaces.rest.request;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CreateAlertRuleRequest(String name, String metricType, String comparisonOperator, Double thresholdValue,
        Integer windowMinutes, List<UUID> notificationChannelIds, UUID ownerTeamId, Boolean enabled, Map<String, Object> extraFilters) {
}
