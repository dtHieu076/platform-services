package com.workflow_platform.core.alert;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlertRuleRepository extends JpaRepository<AlertRuleEntity, UUID> {
    List<AlertRuleEntity> findByEnvironmentId(UUID environmentId);
    Optional<AlertRuleEntity> findByEnvironmentIdAndName(UUID environmentId, String name);
}
