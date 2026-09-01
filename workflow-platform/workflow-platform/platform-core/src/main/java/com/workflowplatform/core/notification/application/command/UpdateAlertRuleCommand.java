package com.workflowplatform.core.notification.application.command;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record UpdateAlertRuleCommand(String environment, UUID alertRuleId, String name, String metricType,
        String comparisonOperator, Double thresholdValue, Integer windowMinutes, List<UUID> notificationChannelIds,
        UUID ownerTeamId, Boolean enabled, Map<String, Object> extraFilters) {
    public UpdateAlertRuleCommand {
        notificationChannelIds = notificationChannelIds == null ? List.of() : List.copyOf(notificationChannelIds);
        extraFilters = extraFilters == null ? Map.of() : Map.copyOf(extraFilters);
    }
}
