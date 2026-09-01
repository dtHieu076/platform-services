package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.SsoConfigurationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface SsoConfigurationSpringDataRepository extends JpaRepository<SsoConfigurationJpaEntity, java.util.UUID> { java.util.Optional<SsoConfigurationJpaEntity> findFirstByOrderByUpdatedAtDesc(); }
