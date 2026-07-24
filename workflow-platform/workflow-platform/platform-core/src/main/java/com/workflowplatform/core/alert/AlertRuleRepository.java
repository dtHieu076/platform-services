package com.workflowplatform.core.alert;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

/** Repository for alert_rules (UC-56). */
public interface AlertRuleRepository extends JpaRepository<AlertRuleEntity, UUID>, AlertRuleRepositoryCustom {

    Optional<AlertRuleEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

}
