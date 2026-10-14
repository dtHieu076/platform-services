package com.workflowplatform.core.integration.dto.response;

import java.time.Instant;
import java.util.List;

/** Response cho GET /api/v1/services/{id}/metrics/range. */
public record ServiceMetricsRangeResponse(
    Instant from,
    Instant to,
    String granularity,
    List<ServiceMetricsResponse> items,
    List<ServiceMetricsResponse> previousItems,
    ServiceMetricsSummary summary,
    ServiceMetricsComparison comparison) {

  public ServiceMetricsRangeResponse {
    items = items == null ? List.of() : List.copyOf(items);
    previousItems = previousItems == null ? List.of() : List.copyOf(previousItems);
    summary = summary == null ? ServiceMetricsSummary.empty() : summary;
    comparison = comparison == null ? ServiceMetricsComparison.empty() : comparison;
  }
}
