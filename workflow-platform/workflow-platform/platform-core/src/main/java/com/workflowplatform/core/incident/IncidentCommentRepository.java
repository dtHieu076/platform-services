package com.workflowplatform.core.incident;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Repository for incident_comments (UC-26 note history). */
public interface IncidentCommentRepository extends JpaRepository<IncidentCommentEntity, UUID> {

    List<IncidentCommentEntity> findByIncidentIdOrderByCreatedAtAsc(UUID incidentId);
}
