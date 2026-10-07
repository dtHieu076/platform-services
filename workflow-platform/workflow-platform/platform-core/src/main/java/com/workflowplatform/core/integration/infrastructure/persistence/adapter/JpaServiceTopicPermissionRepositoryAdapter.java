package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceTopicPermissionJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceTopicPermissionSpringDataRepository;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class JpaServiceTopicPermissionRepositoryAdapter implements ServiceTopicPermissionRepositoryPort {

    private final ServiceTopicPermissionSpringDataRepository repository;
    private final ServiceTopicPermissionJpaMapper mapper;
    private final Clock clock;

    public JpaServiceTopicPermissionRepositoryAdapter(
            ServiceTopicPermissionSpringDataRepository repository,
            ServiceTopicPermissionJpaMapper mapper,
            Clock clock
    ) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void replace(
            UUID serviceId,
            Set<String> topicNames,
            UUID actorId
    ) {
        Objects.requireNonNull(serviceId, "serviceId is required");
        Objects.requireNonNull(actorId, "actorId is required");

        Set<String> normalizedTopicNames = topicNames == null
                ? Set.of()
                : topicNames.stream()
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .filter(name -> !name.isBlank())
                        .collect(Collectors.toUnmodifiableSet());

        /*
         * Giữ nguyên semantics full replacement cho màn quản trị quyền hiện tại.
         *
         * Lưu ý: operation này không được gọi từ deploy.
         */
        repository.deleteByServiceId(serviceId);

        if (normalizedTopicNames.isEmpty()) {
            return;
        }

        repository.saveAll(
                normalizedTopicNames.stream()
                        .map(topicName -> mapper.toEntity(
                                serviceId,
                                UUID.randomUUID(),
                                topicName,
                                actorId,
                                clock.instant()
                        ))
                        .toList()
        );
    }

    @Override
    public void grant(
            UUID serviceId,
            UUID topicId,
            String topicName,
            UUID actorId
    ) {
        Objects.requireNonNull(serviceId, "serviceId is required");
        Objects.requireNonNull(topicId, "topicId is required");
        Objects.requireNonNull(topicName, "topicName is required");
        Objects.requireNonNull(actorId, "actorId is required");

        String normalizedTopicName = topicName.trim();

        if (normalizedTopicName.isBlank()) {
            throw new IllegalArgumentException("topicName must not be blank");
        }

        boolean permissionAlreadyActive = repository
                .findByServiceIdAndTopicIdAndRevokedAtIsNull(serviceId, topicId)
                .isPresent();

        if (permissionAlreadyActive) {
            return;
        }

        repository.save(
                mapper.toEntity(
                        serviceId,
                        topicId,
                        normalizedTopicName,
                        actorId,
                        clock.instant()
                )
        );
    }

    @Override
    public java.util.Optional<ServiceTopicPermissionView> findActiveById(UUID serviceId, UUID permissionId) {
        Objects.requireNonNull(serviceId, "serviceId is required");
        Objects.requireNonNull(permissionId, "permissionId is required");
        return repository.findByIdAndServiceIdAndRevokedAtIsNull(permissionId, serviceId).map(mapper::toView);
    }
    @Override
    public void revoke(UUID serviceId, UUID permissionId, UUID actorId) {
        var entity = repository.findByIdAndServiceIdAndRevokedAtIsNull(permissionId, serviceId).orElseThrow();
        entity.setRevokedAt(clock.instant());
        entity.setRevokedBy(Objects.requireNonNull(actorId, "actorId is required"));
        repository.save(entity);
    }

    @Override
    public List<ServiceTopicPermissionView> list(UUID serviceId) {
        Objects.requireNonNull(serviceId, "serviceId is required");

        return repository
                .findByServiceIdAndRevokedAtIsNull(serviceId)
                .stream()
                .map(mapper::toView)
                .toList();
    }
}