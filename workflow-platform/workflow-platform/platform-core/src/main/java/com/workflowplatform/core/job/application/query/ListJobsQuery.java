package com.workflowplatform.core.job.application.query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ListJobsQuery(
    String environment,
    int page,
    int pageSize,
    List<String> statuses,
    UUID topicId,
    String topicName,
    UUID processDefinitionId,
    UUID processInstanceId,
    UUID lockedByServiceId,
    Instant createdAfter,
    Instant createdBefore,
    String sortBy,
    String sortDir) {

    public ListJobsQuery {
        statuses = statuses == null ? List.of() : List.copyOf(statuses);
    }
}
