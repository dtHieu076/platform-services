package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.ServiceProcessPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceProcessPermissionJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceProcessPermissionSpringDataRepository;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class JpaServiceProcessPermissionRepositoryAdapter implements ServiceProcessPermissionRepositoryPort {
    private final ServiceProcessPermissionSpringDataRepository repository; private final ServiceProcessPermissionJpaMapper mapper; private final Clock clock;
    public JpaServiceProcessPermissionRepositoryAdapter(ServiceProcessPermissionSpringDataRepository repository, ServiceProcessPermissionJpaMapper mapper, Clock clock) { this.repository = repository; this.mapper = mapper; this.clock = clock; }
    public void replace(UUID serviceId, Set<UUID> processDefinitionIds, UUID actorId) { repository.deleteByServiceId(serviceId); repository.saveAll(processDefinitionIds.stream().map(id -> mapper.toEntity(serviceId, id, actorId, clock.instant())).toList()); }
    public List<ServiceProcessPermissionView> list(UUID serviceId) { return repository.findByServiceId(serviceId).stream().map(mapper::toView).toList(); }
}
