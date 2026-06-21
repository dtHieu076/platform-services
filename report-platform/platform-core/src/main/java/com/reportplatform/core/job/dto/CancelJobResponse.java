package com.reportplatform.core.job.dto;

import com.reportplatform.core.job.ReportJobEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelJobResponse {
    private UUID reportRequestId;
    private ReportJobEntity.JobStatus status;
}
