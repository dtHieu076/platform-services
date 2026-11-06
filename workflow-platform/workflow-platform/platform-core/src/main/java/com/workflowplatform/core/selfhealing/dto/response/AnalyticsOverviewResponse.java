package com.workflowplatform.core.selfhealing.dto.response;

import java.util.List;

public record AnalyticsOverviewResponse(
    long totalFailures,
    long resolvedFailures,
    long escalatedFailures,
    double autoFixRate,
    double avgMttrSeconds,
    long llmCalls,
    long llmCallsInvalid,
    List<MttrPointResponse> mttrTrend,
    List<LlmUsagePointResponse> llmUsage) {

  public AnalyticsOverviewResponse {
    mttrTrend = mttrTrend == null ? List.of() : List.copyOf(mttrTrend);
    llmUsage = llmUsage == null ? List.of() : List.copyOf(llmUsage);
  }
}
