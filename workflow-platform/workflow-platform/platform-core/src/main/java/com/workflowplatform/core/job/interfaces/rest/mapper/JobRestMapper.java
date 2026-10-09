package com.workflowplatform.core.job.interfaces.rest.mapper;

import com.workflowplatform.core.job.application.query.GetJobByIdQuery;
import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.interfaces.rest.request.ListJobsRequest;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class JobRestMapper {
  public ListJobsQuery toQuery(String environment, ListJobsRequest request) {
    return new ListJobsQuery(
        environment,
        request.page() <= 0 ? 1 : request.page(),
        request.pageSize() <= 0 ? 20 : request.pageSize(),
        request.statuses(),
        request.topicId(),
        request.topicName(),
        request.processDefinitionId(),
        request.processInstanceId(),
        request.lockedByServiceId(),
        request.createdAfter(),
        request.createdBefore(),
        request.sortBy() == null || request.sortBy().isBlank() ? "createdAt" : request.sortBy(),
        request.sortDir() == null || request.sortDir().isBlank() ? "desc" : request.sortDir());
  }

  public GetJobByIdQuery toQuery(String environment, UUID jobId) {
    return new GetJobByIdQuery(environment, jobId);
  }
}
