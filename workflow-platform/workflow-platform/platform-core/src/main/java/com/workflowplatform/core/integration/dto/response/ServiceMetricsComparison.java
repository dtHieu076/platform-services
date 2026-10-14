package com.workflowplatform.core.integration.dto.response;

/**
 * Delta % so với kỳ liền trước (cùng độ dài range). Null = không có dữ liệu kỳ trước, hoặc không
 * tính được delta.
 */
public record ServiceMetricsComparison(
    Double throughputDeltaPct, Double successRateDeltaPct, Double p95DeltaPct) {

  public static ServiceMetricsComparison empty() {
    return new ServiceMetricsComparison(null, null, null);
  }
}
