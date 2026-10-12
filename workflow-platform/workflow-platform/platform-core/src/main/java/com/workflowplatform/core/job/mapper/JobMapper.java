package com.workflowplatform.core.job.mapper;

import com.workflowplatform.core.job.dto.response.JobDetailResponse;
import com.workflowplatform.core.job.dto.response.JobListItemResponse;
import com.workflowplatform.core.job.dto.response.JobLookupResponse;
import com.workflowplatform.core.job.entity.JobEntity;
import java.util.Map;

public final class JobMapper {

  private JobMapper() {}

  public static JobDetailResponse toDetail(JobEntity entity) {
    if (entity == null) {
      return null;
    }
    return new JobDetailResponse(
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

  public static JobListItemResponse toListItem(JobEntity entity) {
    if (entity == null) {
      return null;
    }
    return new JobListItemResponse(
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

  public static JobLookupResponse toLookup(JobEntity entity) {
    if (entity == null) {
      return null;
    }
    return new JobLookupResponse(
        entity.getId(),
        entity.getZeebeJobKey(),
        entity.getTopicName(),
        entity.getProcessInstanceId(),
        entity.getStatus(),
        entity.effectiveElementId(),
        entity.getElementName());
  }
}
