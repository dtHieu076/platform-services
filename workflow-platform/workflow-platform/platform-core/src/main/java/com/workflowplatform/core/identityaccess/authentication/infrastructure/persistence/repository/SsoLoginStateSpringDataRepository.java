package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.SsoLoginStateJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface SsoLoginStateSpringDataRepository extends JpaRepository<SsoLoginStateJpaEntity, java.util.UUID> { java.util.Optional<SsoLoginStateJpaEntity> findByState(String state); void deleteByState(String state); void deleteByExpiresAtBefore(java.time.Instant now); }
