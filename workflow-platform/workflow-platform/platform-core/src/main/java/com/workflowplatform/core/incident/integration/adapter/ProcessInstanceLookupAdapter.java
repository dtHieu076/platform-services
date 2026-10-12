package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.ProcessInstanceLookupPort;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessInstanceLookupAdapter implements ProcessInstanceLookupPort {

  private final ProcessInstanceRepository repository;

  @Override
  public boolean belongsToEnvironment(UUID processInstanceId, UUID environmentId) {
    if (processInstanceId == null || environmentId == null) {
      return false;
    }
    return repository
        .findById(processInstanceId)
        .filter(entity -> environmentId.equals(entity.getEnvironmentId()))
        .isPresent();
  }
}
