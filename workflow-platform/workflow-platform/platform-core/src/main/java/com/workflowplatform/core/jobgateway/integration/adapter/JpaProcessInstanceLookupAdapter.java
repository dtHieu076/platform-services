package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.jobgateway.integration.ProcessInstanceLookupPort;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class JpaProcessInstanceLookupAdapter implements ProcessInstanceLookupPort {

  private final ProcessInstanceRepository repository;

  @Override
  public Optional<UUID> findEnvironmentIdByProcessInstanceId(UUID processInstanceId) {
    if (processInstanceId == null) {
      return Optional.empty();
    }
    return repository.findById(processInstanceId).map(entity -> entity.getEnvironmentId());
  }

  @Override
  public Optional<UUID> findInstanceIdByZeebeProcessInstanceKey(long zeebeProcessInstanceKey) {

    if (zeebeProcessInstanceKey <= 0L) {
      return Optional.empty();
    }

    return Optional.of(ProcessInstanceEntity.deterministicId(zeebeProcessInstanceKey));
  }
}
