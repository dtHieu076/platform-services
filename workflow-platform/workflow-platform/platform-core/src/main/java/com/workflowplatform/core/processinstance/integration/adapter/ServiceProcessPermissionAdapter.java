package com.workflowplatform.core.processinstance.integration.adapter;

import com.workflowplatform.core.integration.repository.ServiceProcessPermissionRepository;
import com.workflowplatform.core.processinstance.integration.port.ServiceProcessPermissionPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ServiceProcessPermissionAdapter implements ServiceProcessPermissionPort {

  private final ServiceProcessPermissionRepository repository;

  @Override
  public boolean isGranted(UUID serviceId, UUID processDefinitionId) {
    if (serviceId == null || processDefinitionId == null) {
      return false;
    }
    return repository.existsByServiceIdAndProcessDefinitionId(serviceId, processDefinitionId);
  }
}
