package com.workflowplatform.core.job.infrastructure.persistence.mapper;

import com.workflowplatform.core.job.application.view.JobDetailView;
import com.workflowplatform.core.job.application.view.JobListItemView;
import com.workflowplatform.core.job.application.view.JobLookupView;
import com.workflowplatform.core.job.domain.model.Job;
import com.workflowplatform.core.job.domain.valueobject.ElementId;
import com.workflowplatform.core.job.domain.valueobject.ElementName;
import com.workflowplatform.core.job.domain.valueobject.JobErrorDetails;
import com.workflowplatform.core.job.domain.valueobject.JobErrorMessage;
import com.workflowplatform.core.job.domain.valueobject.JobId;
import com.workflowplatform.core.job.domain.valueobject.JobProcessingDuration;
import com.workflowplatform.core.job.domain.valueobject.JobRetryCount;
import com.workflowplatform.core.job.domain.valueobject.JobRetryRemaining;
import com.workflowplatform.core.job.domain.valueobject.JobStatus;
import com.workflowplatform.core.job.domain.valueobject.ProcessDefinitionId;
import com.workflowplatform.core.job.domain.valueobject.ProcessInstanceId;
import com.workflowplatform.core.job.domain.valueobject.ServiceId;
import com.workflowplatform.core.job.domain.valueobject.TopicId;
import com.workflowplatform.core.job.domain.valueobject.TopicName;
import com.workflowplatform.core.job.domain.valueobject.WorkerInstanceId;
import com.workflowplatform.core.job.domain.valueobject.ZeebeJobKey;
import com.workflowplatform.core.job.infrastructure.persistence.entity.JobJpaEntity;
import java.util.Map;

public final class JobJpaMapper {
    public Job toDomain(JobJpaEntity entity) {
        return new Job(
            JobId.of(entity.getId()),
            ZeebeJobKey.of(entity.getZeebeJobKey()),
            TopicId.of(entity.getTopicId()),
            TopicName.of(entity.getTopicName()),
            ProcessDefinitionId.of(entity.getProcessDefinitionId()),
            ProcessInstanceId.of(entity.getProcessInstanceId()),
            entity.getProcessKey(),
            entity.getBusinessKey(),
            ElementId.of(entity.effectiveElementId()),
            ElementName.of(entity.getElementName()),
            JobStatus.of(entity.getStatus()),
            ServiceId.of(entity.getLockedByServiceId()),
            WorkerInstanceId.of(entity.getWorkerInstanceId()),
            entity.getLockExpiryTime(),
            JobRetryCount.of(entity.getRetryCount()),
            JobRetryRemaining.of(entity.getRetryRemaining()),
            JobProcessingDuration.of(entity.getProcessingDurationMs()),
            JobErrorMessage.of(entity.getErrorMessage()),
            JobErrorDetails.of(entity.getErrorDetails()),
            entity.getVariables() == null ? Map.of() : entity.getVariables(),
            entity.getCreatedAt(),
            entity.getCompletedAt());
    }

    public JobListItemView toListItem(JobJpaEntity entity) {
        return new JobListItemView(
            entity.getId(),
            entity.getZeebeJobKey(),
            entity.getTopicName(),
            entity.getProcessInstanceId(),
            entity.getProcessKey(),
            entity.getBusinessKey(),
            entity.effectiveElementId(),
            entity.getElementName(),
            entity.getStatus(),
            entity.getLockedByServiceId(),
            entity.getLockedByServiceName(),
            entity.getWorkerInstanceId(),
            entity.getLockExpiryTime(),
            entity.getRetryCount(),
            entity.getRetryRemaining(),
            entity.getProcessingDurationMs(),
            entity.getErrorMessage(),
            entity.getCreatedAt(),
            entity.getCompletedAt());
    }

    public JobDetailView toDetail(JobJpaEntity entity) {
        return new JobDetailView(
            entity.getId(),
            entity.getZeebeJobKey(),
            entity.getTopicId(),
            entity.getTopicName(),
            entity.getProcessDefinitionId(),
            entity.getProcessInstanceId(),
            entity.getProcessKey(),
            entity.getBusinessKey(),
            entity.effectiveElementId(),
            entity.getElementName(),
            entity.getStatus(),
            entity.getLockedByServiceId(),
            entity.getLockedByServiceName(),
            entity.getWorkerInstanceId(),
            entity.getLockExpiryTime(),
            entity.getRetryCount(),
            entity.getRetryRemaining(),
            entity.getProcessingDurationMs(),
            entity.getErrorMessage(),
            entity.getErrorDetails(),
            entity.getVariables() == null ? Map.of() : entity.getVariables(),
            entity.getCreatedAt(),
            entity.getCompletedAt());
    }

    public JobLookupView toLookup(JobJpaEntity entity) {
        return new JobLookupView(
            entity.getId(),
            entity.getZeebeJobKey(),
            entity.getTopicName(),
            entity.getProcessInstanceId(),
            entity.getStatus(),
            entity.effectiveElementId(),
            entity.getElementName());
    }
}
