package com.reportplatform.core.job.application.view;

import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.job.domain.model.OutputFormat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record JobStatusView(
        UUID jobId,
        UUID tenantId,
        UUID consumerId,
        UUID definitionId,
        String correlationId,
        OutputFormat outputFormat,
        JobChannel channel,
        JobStatus status,
        String lastFailureReason,
        int attemptsUsed,
        int maxRetryAttempts,
        List<StatusHistoryView> history,
        Instant submittedAt,
        Instant completedAt
) {}
