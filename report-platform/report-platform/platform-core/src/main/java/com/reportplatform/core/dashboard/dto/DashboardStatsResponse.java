package com.reportplatform.core.dashboard.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DashboardStatsResponse {
    private long totalJobsToday;
    private double successRateToday;
    private long pendingDLQ;
    private long activeTenantsCount;
    private double avgRenderTimeMs;
    private List<JobStatusSummaryDto> byStatus;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class JobStatusSummaryDto {
        private String status;
        private long count;
    }
}
