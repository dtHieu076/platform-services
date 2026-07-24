package com.reportplatform.core.job.application.view;

import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobStatus;

import java.time.Instant;
import java.util.UUID;

public record JobSummaryView(
        UUID jobId, UUID tenantId, UUID consumerId, UUID definitionId,
        String correlationId, JobChannel channel, JobStatus status,
        Instant submittedAt, Instant completedAt
) {}
