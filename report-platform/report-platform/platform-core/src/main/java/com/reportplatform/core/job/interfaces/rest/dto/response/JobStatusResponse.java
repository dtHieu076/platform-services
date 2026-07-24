package com.reportplatform.core.job.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.job.domain.model.OutputFormat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record JobStatusResponse(
        UUID jobId, UUID tenantId, UUID consumerId, UUID definitionId,
        String correlationId, OutputFormat outputFormat, JobChannel channel,
        JobStatus status, String lastFailureReason,
        int attemptsUsed, int maxRetryAttempts,
        List<StatusHistoryResponse> history,
        Instant submittedAt, Instant completedAt
) {}
