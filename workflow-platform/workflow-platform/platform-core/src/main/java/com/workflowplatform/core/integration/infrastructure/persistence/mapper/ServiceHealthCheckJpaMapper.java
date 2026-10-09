package com.workflowplatform.core.integration.infrastructure.persistence.mapper;

import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
import com.workflowplatform.core.integration.domain.model.ServiceHealthCheck;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceHealthCheckJpaEntity;
import org.springframework.stereotype.Component;

@Component
public final class ServiceHealthCheckJpaMapper {
  public ServiceHealthCheckJpaEntity toEntity(ServiceHealthCheck d) {
    var e = new ServiceHealthCheckJpaEntity();
    e.setId(d.id());
    e.setServiceId(d.serviceId());
    e.setStatus(d.status().dbValue());
    e.setMessage(d.message());
    e.setLatencyMs(d.latencyMs());
    e.setMetadata(d.metadata());
    e.setCheckedAt(d.checkedAt());
    return e;
  }

  public ServiceHealthCheckView toView(ServiceHealthCheckJpaEntity e) {
    return new ServiceHealthCheckView(
        e.getId(),
        e.getServiceId(),
        e.getStatus(),
        e.getMessage(),
        e.getLatencyMs(),
        e.getMetadata(),
        e.getCheckedAt());
  }
}
