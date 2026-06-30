package com.workflow_platform.core.incident;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface IncidentCommentRepository extends JpaRepository<IncidentCommentEntity, UUID> {
    List<IncidentCommentEntity> findByIncidentId(UUID incidentId);
}
