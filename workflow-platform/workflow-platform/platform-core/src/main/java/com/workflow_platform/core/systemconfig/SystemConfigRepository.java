package com.workflow_platform.core.systemconfig;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SystemConfigRepository extends JpaRepository<SystemConfigEntity, UUID> {
    Optional<SystemConfigEntity> findByEnvironmentIdAndConfigGroupAndConfigKey(UUID environmentId, String configGroup,
            String configKey);

    List<SystemConfigEntity> findByEnvironmentId(UUID environmentId);
}
