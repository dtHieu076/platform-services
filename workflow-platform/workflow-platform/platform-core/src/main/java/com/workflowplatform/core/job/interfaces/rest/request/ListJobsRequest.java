package com.workflowplatform.core.job.interfaces.rest.request;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ListJobsRequest(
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
}
