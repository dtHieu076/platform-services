package com.workflowplatform.core.systemconfig;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/** Repository for environments (UC-44). */
public interface EnvironmentRepository extends JpaRepository<EnvironmentEntity, UUID> {

    Optional<EnvironmentEntity> findByName(String name);
}
