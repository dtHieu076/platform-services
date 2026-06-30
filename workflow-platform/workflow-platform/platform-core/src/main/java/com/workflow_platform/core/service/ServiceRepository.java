package com.workflow_platform.core.service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceRepository extends JpaRepository<ServiceEntity, UUID> {
    Optional<ServiceEntity> findByEnvironmentIdAndNameAndDeletedAtIsNull(UUID environmentId, String name);
    List<ServiceEntity> findByEnvironmentIdAndDeletedAtIsNull(UUID environmentId);
}
