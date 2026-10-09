package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.ServiceProcessPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceProcessPermissionJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceProcessPermissionSpringDataRepository;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaServiceProcessPermissionRepositoryAdapter
    implements ServiceProcessPermissionRepositoryPort {

  private final ServiceProcessPermissionSpringDataRepository repository;
  private final ServiceProcessPermissionJpaMapper mapper;
  private final ClockPort clock;

  public void replace(UUID serviceId, Set<UUID> processDefinitionIds, UUID actorId) {
    repository.deleteByServiceId(serviceId);
    repository.saveAll(
        processDefinitionIds.stream()
            .map(id -> mapper.toEntity(serviceId, id, actorId, clock.now()))
            .toList());
  }

  public List<ServiceProcessPermissionView> list(UUID serviceId) {
    return repository.findByServiceId(serviceId).stream().map(mapper::toView).toList();
  }
}
