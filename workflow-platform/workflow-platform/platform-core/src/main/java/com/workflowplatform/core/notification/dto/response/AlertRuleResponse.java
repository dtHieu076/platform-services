package com.workflowplatform.core.notification.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AlertRuleResponse(
    UUID id,
    String name,
    String metricType,
    String comparisonOperator,
    BigDecimal thresholdValue,
    Integer windowMinutes,
    List<UUID> notificationChannelIds,
    UUID ownerTeamId,
    Map<String, Object> extraFilters,
    Boolean enabled,
    Instant createdAt) {

  public AlertRuleResponse {
    notificationChannelIds =
        notificationChannelIds == null ? List.of() : List.copyOf(notificationChannelIds);
    extraFilters = extraFilters == null ? Map.of() : Map.copyOf(extraFilters);
  }
}
