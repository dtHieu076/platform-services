package com.reportplatform.core.dashboard.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.dto.JobSummaryResponse;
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
public class DashboardSummaryResponse {
    private DashboardStatsResponse stats;
    private List<JobSummaryResponse> recentJobs;
}
