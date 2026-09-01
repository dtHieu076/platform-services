package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceTopicPermissionJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceTopicPermissionSpringDataRepository;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class JpaServiceTopicPermissionRepositoryAdapter implements ServiceTopicPermissionRepositoryPort {

    private final ServiceTopicPermissionSpringDataRepository repository;
    private final ServiceTopicPermissionJpaMapper mapper;
    private final Clock clock;

    public JpaServiceTopicPermissionRepositoryAdapter(
            ServiceTopicPermissionSpringDataRepository repository,
            ServiceTopicPermissionJpaMapper mapper,
            Clock clock
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public void replace(UUID serviceId, Set<String> topicNames, UUID actorId) {
        repository.deleteByServiceId(serviceId);
        repository.saveAll(topicNames.stream()
                .map(name -> mapper.toEntity(serviceId, UUID.randomUUID(), name, actorId, clock.instant()))
                .toList()
        );
    }

    @Override
    public List<ServiceTopicPermissionView> list(UUID serviceId) {
        return repository.findByServiceIdAndRevokedAtIsNull(serviceId)
                .stream()
                .map(mapper::toView)
                .toList();
    }
}