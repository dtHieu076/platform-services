package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceProcessPermissionSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.ServiceProcessPermissionPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ServiceProcessPermissionAdapter implements ServiceProcessPermissionPort {

  private final ServiceProcessPermissionSpringDataRepository repository;

  @Override
  public boolean isGranted(UUID serviceId, UUID processDefinitionId) {
    if (serviceId == null || processDefinitionId == null) {
      return false;
    }
    return repository.existsByServiceIdAndProcessDefinitionId(serviceId, processDefinitionId);
  }
}
