package com.workflowplatform.core.integration.infrastructure.persistence.mapper;

import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceProcessPermissionJpaEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ServiceProcessPermissionJpaMapper {
  public ServiceProcessPermissionJpaEntity toEntity(
      UUID serviceId, UUID processDefinitionId, UUID actorId, Instant now) {
    var e = new ServiceProcessPermissionJpaEntity();
    e.setId(UUID.randomUUID());
    e.setServiceId(serviceId);
    e.setProcessDefinitionId(processDefinitionId);
    e.setGrantedAt(now);
    e.setGrantedBy(actorId);
    return e;
  }

  public ServiceProcessPermissionView toView(ServiceProcessPermissionJpaEntity e) {
    return new ServiceProcessPermissionView(
        e.getId(),
        e.getServiceId(),
        e.getProcessDefinitionId(),
        e.getGrantedAt(),
        e.getGrantedBy());
  }
}
