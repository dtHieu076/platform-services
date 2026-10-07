package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceProcessPermissionSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.ServiceProcessPermissionPort;
import java.util.Objects;
import java.util.UUID;

/**
 * Adapter nối ServiceProcessPermissionPort của processinstance với bảng service_process_permissions
 * của integration module.
 *
 * <p>Đọc trực tiếp qua Spring Data JPA repository của module kia — cách này giống với các adapter
 * cross-module khác trong codebase (JobQueryAdapter, IncidentQueryAdapter, ...).
 */
public final class ServiceProcessPermissionAdapter implements ServiceProcessPermissionPort {

  private final ServiceProcessPermissionSpringDataRepository repository;

  public ServiceProcessPermissionAdapter(ServiceProcessPermissionSpringDataRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository");
  }

  @Override
  public boolean isGranted(UUID serviceId, UUID processDefinitionId) {
    if (serviceId == null || processDefinitionId == null) {
      return false;
    }
    return repository.existsByServiceIdAndProcessDefinitionId(serviceId, processDefinitionId);
  }
}
