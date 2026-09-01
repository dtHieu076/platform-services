package com.workflowplatform.core.job.interfaces.rest.mapper;

import com.workflowplatform.core.job.application.query.GetJobByIdQuery;
import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.application.view.JobDetailView;
import com.workflowplatform.core.job.application.view.JobListItemView;
import com.workflowplatform.core.job.application.view.JobLookupView;
import com.workflowplatform.core.job.application.view.JobPageView;
import com.workflowplatform.core.job.interfaces.rest.request.ListJobsRequest;
import com.workflowplatform.core.job.interfaces.rest.response.JobDetailResponse;
import com.workflowplatform.core.job.interfaces.rest.response.JobListItemResponse;
import com.workflowplatform.core.job.interfaces.rest.response.JobLookupResponse;
import com.workflowplatform.core.job.interfaces.rest.response.JobPageResponse;
import java.util.UUID;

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

    public JobPageResponse toResponse(JobPageView view) {
        return new JobPageResponse(view.items().stream().map(this::toResponse).toList(), view.totalItems(), view.page(), view.pageSize());
    }

    public JobListItemResponse toResponse(JobListItemView view) {
        return new JobListItemResponse(
            view.id(),
            view.zeebeJobKey(),
            view.topicName(),
            view.processInstanceId(),
            view.processKey(),
            view.businessKey(),
            view.elementId(),
            view.elementName(),
            view.status(),
            view.lockedByServiceId(),
            view.lockedByServiceName(),
            view.workerInstanceId(),
            view.lockExpiryTime(),
            view.retryCount(),
            view.retryRemaining(),
            view.processingDurationMs(),
            view.errorMessage(),
            view.createdAt(),
            view.completedAt());
    }

    public JobDetailResponse toResponse(JobDetailView view) {
        return new JobDetailResponse(
            view.id(),
            view.zeebeJobKey(),
            view.topicId(),
            view.topicName(),
            view.processDefinitionId(),
            view.processInstanceId(),
            view.processKey(),
            view.businessKey(),
            view.elementId(),
            view.elementName(),
            view.status(),
            view.lockedByServiceId(),
            view.lockedByServiceName(),
            view.workerInstanceId(),
            view.lockExpiryTime(),
            view.retryCount(),
            view.retryRemaining(),
            view.processingDurationMs(),
            view.errorMessage(),
            view.errorDetails(),
            view.variables(),
            view.createdAt(),
            view.completedAt());
    }

    public JobLookupResponse toResponse(JobLookupView view) {
        return new JobLookupResponse(view.id(), view.zeebeJobKey(), view.topicName(), view.processInstanceId(), view.status(), view.elementId(), view.elementName());
    }
}
