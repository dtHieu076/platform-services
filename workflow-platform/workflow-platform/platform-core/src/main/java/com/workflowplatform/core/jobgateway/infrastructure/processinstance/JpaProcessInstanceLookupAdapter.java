package com.workflowplatform.core.jobgateway.infrastructure.processinstance;

import com.workflowplatform.core.jobgateway.application.port.out.ProcessInstanceLookupPort;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Adapter tra cứu process instance từ shadow DB của Platform. */
public final class JpaProcessInstanceLookupAdapter implements ProcessInstanceLookupPort {

  private final ProcessInstanceSpringDataRepository repository;

  public JpaProcessInstanceLookupAdapter(ProcessInstanceSpringDataRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository");
  }

  @Override
  public Optional<UUID> findEnvironmentIdByProcessInstanceId(UUID processInstanceId) {
    if (processInstanceId == null) {
      return Optional.empty();
    }
    return repository.findById(processInstanceId).map(entity -> entity.getEnvironmentId());
  }

  @Override
  public Optional<UUID> findInstanceIdByZeebeProcessInstanceKey(long zeebeProcessInstanceKey) {
    return repository
        .findByZeebeProcessInstanceKey(zeebeProcessInstanceKey)
        .map(entity -> entity.getId());
  }
}
