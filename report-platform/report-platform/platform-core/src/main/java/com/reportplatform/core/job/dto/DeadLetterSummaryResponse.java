package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.entity.DeadLetterRecordEntity;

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
public class DeadLetterSummaryResponse {
    private UUID id;
    private UUID jobId;
    private String failedStep;
    private Short attemptCount;
    private DeadLetterRecordEntity.DeadLetterStatus status;
    private Instant createdAt;
}
