package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceSpringDataRepository extends JpaRepository<ServiceJpaEntity, UUID> {
    boolean existsByEnvironmentIdAndNameAndDeletedAtIsNull(UUID environmentId, String name);
    Optional<ServiceJpaEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
    Page<ServiceJpaEntity> findByEnvironmentIdAndDeletedAtIsNull(UUID environmentId, Pageable pageable);
}
