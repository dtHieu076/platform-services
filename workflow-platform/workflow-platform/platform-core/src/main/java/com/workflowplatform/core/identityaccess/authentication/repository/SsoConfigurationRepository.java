package com.workflowplatform.core.identityaccess.authentication.repository;

import com.workflowplatform.core.identityaccess.authentication.entity.SsoConfigurationEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SsoConfigurationRepository extends JpaRepository<SsoConfigurationEntity, UUID> {

    Optional<SsoConfigurationEntity> findFirstByOrderByUpdatedAtDesc();
}