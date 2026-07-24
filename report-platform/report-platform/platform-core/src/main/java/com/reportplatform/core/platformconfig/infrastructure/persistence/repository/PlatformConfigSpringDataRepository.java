package com.reportplatform.core.platformconfig.infrastructure.persistence.repository;

import com.reportplatform.core.platformconfig.infrastructure.persistence.entity.PlatformConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlatformConfigSpringDataRepository extends JpaRepository<PlatformConfigJpaEntity, UUID> {
    Optional<PlatformConfigJpaEntity> findByConfigKey(String key);
    boolean existsByConfigKey(String key);
}
