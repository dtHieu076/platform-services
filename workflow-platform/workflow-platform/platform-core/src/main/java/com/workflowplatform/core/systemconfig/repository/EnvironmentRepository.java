package com.workflowplatform.core.systemconfig.repository;

import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnvironmentRepository extends JpaRepository<EnvironmentEntity, UUID> {

  Optional<EnvironmentEntity> findByName(String name);

  boolean existsByName(String name);
}
