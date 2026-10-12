package com.workflowplatform.core.incident.repository;

import com.workflowplatform.core.incident.entity.IncidentCommentEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentCommentRepository extends JpaRepository<IncidentCommentEntity, UUID> {

  List<IncidentCommentEntity> findByIncidentIdOrderByCreatedAtAsc(UUID incidentId);
}
