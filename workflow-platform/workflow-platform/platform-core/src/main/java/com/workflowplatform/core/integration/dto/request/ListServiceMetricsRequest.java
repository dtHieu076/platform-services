package com.workflowplatform.core.integration.dto.request;

import com.workflowplatform.core.integration.entity.enums.MetricsGranularity;
import java.time.Instant;

/**
 * Request cho GET /api/v1/services/{id}/metrics/range.
 *
 * <p>Reserved cho Phase 2 (failure breakdown) — sẽ dùng thêm topFailuresLimit.
 */
public record ListServiceMetricsRequest(
    Instant from, Instant to, MetricsGranularity granularity, Boolean comparePrevious) {

  public boolean comparePreviousOrDefault() {
    return Boolean.TRUE.equals(comparePrevious);
  }
}
