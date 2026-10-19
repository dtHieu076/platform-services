package com.workflowplatform.core.processinstance.integration.adapter;

import com.workflowplatform.core.job.entity.JobProjectionEntity;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceJobResponse;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Cross-module: query job data cho process instance detail + history. activeJobs() trả DTO sẵn; các
 * method khác leak JobEntity (giống code cũ). Sẽ chuyển sang service của module job khi module đó
 * refactor.
 */
@Component
@RequiredArgsConstructor
public class JobQueryAdapter {

  private static final List<String> ACTIVE_STATUSES = List.of("pending", "locked");

   private final JobProjectionRepository repository;

  public List<ProcessInstanceJobResponse> activeJobs(UUID processInstanceId) {
    return repository.findAll().stream()
        .filter(e -> processInstanceId.equals(e.getProcessInstanceId()))
        .filter(e -> ACTIVE_STATUSES.contains(e.getStatus()))
        .map(this::toActiveJobResponse)
        .toList();
  }

  public List<JobProjectionEntity> findByProcessInstanceIdAndStatusIn(
      UUID processInstanceId, Collection<String> statuses) {
    return repository.findByProcessInstanceIdAndStatusIn(processInstanceId, statuses);
  }

  private ProcessInstanceJobResponse toActiveJobResponse(JobProjectionEntity e) {
    return new ProcessInstanceJobResponse(
        null, // ID nội bộ không còn tồn tại; zeebeKey là khóa chính
        e.getZeebeKey(),
        e.getTopicName(),
        e.getProcessInstanceId(),
        e.effectiveElementId(),
        e.getElementName(),
        e.getStatus(),
        e.getLockedByServiceId(),
        e.getLockedByServiceName(),
        e.getWorkerInstanceId(),
        e.getLockExpiryTime(),
        e.getRetryRemaining(),
        e.getCreatedAt());
  }
}
