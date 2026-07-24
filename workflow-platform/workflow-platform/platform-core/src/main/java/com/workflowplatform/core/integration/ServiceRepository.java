package com.workflowplatform.core.integration;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/** Repository for services (UC-33 -> UC-40). */
public interface ServiceRepository extends JpaRepository<ServiceEntity, UUID>, ServiceRepositoryCustom {

    Optional<ServiceEntity> findByEnvironmentIdAndNameAndDeletedAtIsNull(UUID environmentId, String name);

    Optional<ServiceEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

    long countByEnvironmentIdAndConnectionStatus(UUID environmentId, String connectionStatus);

    boolean existsByOwnerTeamIdAndDeletedAtIsNull(UUID ownerTeamId);
}
