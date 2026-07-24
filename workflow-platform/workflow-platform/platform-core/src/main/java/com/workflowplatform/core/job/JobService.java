package com.workflowplatform.core.job;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.job.dto.JobResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service contract for Job shadow record queries (UC-24, UC-32).
 * Implementation reads exclusively from the "jobs" table maintained by the Sync
 * Consumer.
 */
public interface JobService {

    // UC-24 / UC-32: list jobs filtered by status (pending/locked or
    // completed/failed) and other criteria
    PageResponse<JobResponse> list(String environment, Integer page, Integer pageSize, List<String> status,
            UUID topicId, String topicName, UUID processDefinitionId, UUID processInstanceId,
            UUID lockedByServiceId, Instant createdAfter, Instant createdBefore,
            String sortBy, String sortDir);

    JobResponse getById(String environment, UUID id);
}
