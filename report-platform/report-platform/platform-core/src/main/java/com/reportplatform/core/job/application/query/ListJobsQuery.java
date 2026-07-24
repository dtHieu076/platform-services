package com.reportplatform.core.job.application.query;

import com.reportplatform.core.job.domain.model.JobStatus;

import java.time.Instant;
import java.util.UUID;

public record ListJobsQuery(
        UUID tenantId, UUID consumerId, UUID definitionId,
        JobStatus status, Instant fromTime, Instant toTime,
        int page, int pageSize
) {
    public ListJobsQuery {
        if (page < 0) throw new IllegalArgumentException("page >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 0..200");
    }
}
