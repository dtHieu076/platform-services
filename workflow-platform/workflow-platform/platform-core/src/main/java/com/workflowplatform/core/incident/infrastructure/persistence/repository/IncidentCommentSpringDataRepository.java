package com.workflowplatform.core.incident.infrastructure.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentCommentJpaEntity;

public interface IncidentCommentSpringDataRepository
        extends JpaRepository<IncidentCommentJpaEntity, UUID> {

    List<IncidentCommentJpaEntity>
            findByIncidentIdOrderByCreatedAtAsc(
                    UUID incidentId
            );
}
