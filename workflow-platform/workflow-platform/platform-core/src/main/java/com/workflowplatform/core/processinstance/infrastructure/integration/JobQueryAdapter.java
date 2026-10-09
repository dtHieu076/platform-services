package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.job.infrastructure.persistence.entity.JobJpaEntity;
import com.workflowplatform.core.job.infrastructure.persistence.repository.JobSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.JobQueryPort;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceJobView;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JobQueryAdapter implements JobQueryPort {

  private static final List<String> ACTIVE_STATUSES = List.of("pending", "locked");

  private final JobSpringDataRepository repository;

  @Override
  public List<ProcessInstanceJobView> activeJobs(UUID processInstanceId) {
    return repository.findAll().stream()
        .filter(e -> processInstanceId.equals(e.getProcessInstanceId()))
        .filter(e -> ACTIVE_STATUSES.contains(e.getStatus()))
        .map(this::toView)
        .toList();
  }

  private ProcessInstanceJobView toView(JobJpaEntity e) {
    return new ProcessInstanceJobView(
        e.getId(),
        e.getZeebeJobKey(),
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
