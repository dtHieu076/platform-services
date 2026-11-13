package com.workflowplatform.core.selfhealing.api.dto;

import java.time.Instant;
import java.util.List;

public final class AnalyticsContracts {

    private AnalyticsContracts() {
    }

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

    public record MttrPointResponse(Instant bucket, double avgMttrSeconds, long resolvedCount) {
    }

    public record LlmUsagePointResponse(Instant bucket, long calls, long invalid) {
    }
}