package com.workflowplatform.core.notification.dto.request;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record UpdateAlertRuleRequest(
    String name,
    String metricType,
    String comparisonOperator,
    BigDecimal thresholdValue,
    Integer windowMinutes,
    List<UUID> notificationChannelIds,
    UUID ownerTeamId,
    Boolean enabled,
    Map<String, Object> extraFilters) {

  public UpdateAlertRuleRequest {
    notificationChannelIds =
        notificationChannelIds == null ? List.of() : List.copyOf(notificationChannelIds);
    extraFilters = extraFilters == null ? Map.of() : Map.copyOf(extraFilters);
  }
}
