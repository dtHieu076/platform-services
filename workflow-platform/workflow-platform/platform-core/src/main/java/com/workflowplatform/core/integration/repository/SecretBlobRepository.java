package com.workflowplatform.core.integration.repository;

import com.workflowplatform.core.integration.entity.SecretBlobEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecretBlobRepository extends JpaRepository<SecretBlobEntity, String> {}
