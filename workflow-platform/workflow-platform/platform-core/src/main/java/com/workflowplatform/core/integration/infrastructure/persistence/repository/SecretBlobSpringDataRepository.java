package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.SecretBlobJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecretBlobSpringDataRepository
    extends JpaRepository<SecretBlobJpaEntity, String> {}
