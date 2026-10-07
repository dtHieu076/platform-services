package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.SecretBlobJpaEntity;

public interface SecretBlobSpringDataRepository extends JpaRepository<SecretBlobJpaEntity, String> {

}
