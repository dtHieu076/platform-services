package com.workflowplatform.core.selfhealing.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.selfhealing.domain.entity.SelfHealingEnvironmentConfigEntity;

public interface SelfHealingEnvironmentConfigRepository
    extends JpaRepository<SelfHealingEnvironmentConfigEntity, UUID> {

  Optional<SelfHealingEnvironmentConfigEntity> findByEnvironmentId(UUID environmentId);
}
