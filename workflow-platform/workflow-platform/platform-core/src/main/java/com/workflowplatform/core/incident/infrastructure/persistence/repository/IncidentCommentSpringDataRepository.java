package com.workflowplatform.core.incident.infrastructure.persistence.repository;

import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentCommentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface IncidentCommentSpringDataRepository extends JpaRepository<IncidentCommentJpaEntity, UUID> {
    List<IncidentCommentJpaEntity> findByIncidentIdOrderByCreatedAtAsc(UUID incidentId);
}
