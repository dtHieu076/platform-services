package com.workflowplatform.core.notification.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CreateAlertRuleRequest(
    @NotBlank(message = "Name is required") @Size(max = 255) String name,
    @NotBlank(message = "Metric type is required") @Size(max = 100) String metricType,
    @NotBlank(message = "Comparison operator is required") String comparisonOperator,
    @NotNull(message = "Threshold value is required") @DecimalMin(value = "0.0", inclusive = true)
        BigDecimal thresholdValue,
    @NotNull(message = "Window minutes is required")
        @Min(value = 1, message = "Window must be at least 1 minute")
        Integer windowMinutes,
    List<UUID> notificationChannelIds,
    UUID ownerTeamId,
    Boolean enabled,
    Map<String, Object> extraFilters) {

  public CreateAlertRuleRequest {
    notificationChannelIds =
        notificationChannelIds == null ? List.of() : List.copyOf(notificationChannelIds);
    extraFilters = extraFilters == null ? Map.of() : Map.copyOf(extraFilters);
  }

  /** Trả channel đầu tiên (schema chỉ có 1 channel). */
  public UUID primaryChannelId() {
    return notificationChannelIds.isEmpty() ? null : notificationChannelIds.get(0);
  }
}
