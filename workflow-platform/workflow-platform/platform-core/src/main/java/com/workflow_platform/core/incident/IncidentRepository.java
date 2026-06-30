package com.workflow_platform.core.incident;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IncidentRepository extends JpaRepository<IncidentEntity, UUID> {
    Optional<IncidentEntity> findByCamundaIncidentId(String camundaIncidentId);
    List<IncidentEntity> findByProcessInstanceIdAndStatus(UUID processInstanceId, String status);
    List<IncidentEntity> findByTopicIdAndStatus(UUID topicId, String status);
    List<IncidentEntity> findByStatusOrderByCreatedAtDesc(String status);
}
