package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.platform.entity.SelfHealingEnvironmentConfigEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SelfHealingEnvironmentConfigRepository
    extends JpaRepository<SelfHealingEnvironmentConfigEntity, UUID> {

  Optional<SelfHealingEnvironmentConfigEntity> findByEnvironmentId(UUID environmentId);
}
