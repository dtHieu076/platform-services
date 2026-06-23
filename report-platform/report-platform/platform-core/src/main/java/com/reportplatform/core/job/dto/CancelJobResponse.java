package com.reportplatform.core.job.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

import com.reportplatform.core.job.entity.ReportJobEntity;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelJobResponse {
    private UUID reportRequestId;
    private ReportJobEntity.JobStatus status;
}
