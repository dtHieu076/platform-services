package com.workflowplatform.core.identityaccess.authentication.repository;

import com.workflowplatform.core.identityaccess.authentication.entity.SsoLoginStateEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SsoLoginStateRepository extends JpaRepository<SsoLoginStateEntity, UUID> {

    Optional<SsoLoginStateEntity> findByState(String state);

    void deleteByState(String state);

    void deleteByExpiresAtBefore(Instant now);
}