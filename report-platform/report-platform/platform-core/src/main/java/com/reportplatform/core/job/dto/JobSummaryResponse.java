package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.entity.ReportJobEntity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JobSummaryResponse {
    private UUID reportRequestId;
    private UUID tenantId;
    private String reportCode;
    private ReportJobEntity.JobStatus status;
    private Instant createdAt;
    private Instant completedAt;
}
