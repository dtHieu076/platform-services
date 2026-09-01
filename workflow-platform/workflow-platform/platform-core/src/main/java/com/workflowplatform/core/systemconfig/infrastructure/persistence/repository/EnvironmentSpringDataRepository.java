package com.workflowplatform.core.systemconfig.infrastructure.persistence.repository;

import com.workflowplatform.core.systemconfig.infrastructure.persistence.entity.EnvironmentJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnvironmentSpringDataRepository extends JpaRepository<EnvironmentJpaEntity, UUID> {
    Optional<EnvironmentJpaEntity> findByName(String name);
    boolean existsByName(String name);
}
