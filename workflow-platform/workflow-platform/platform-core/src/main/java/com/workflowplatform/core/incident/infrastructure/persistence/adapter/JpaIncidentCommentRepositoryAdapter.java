package com.workflowplatform.core.incident.infrastructure.persistence.adapter;

import com.workflowplatform.core.incident.application.port.out.IncidentCommentRepositoryPort;
import com.workflowplatform.core.incident.domain.model.IncidentComment;
import com.workflowplatform.core.incident.infrastructure.persistence.mapper.IncidentCommentJpaMapper;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentCommentSpringDataRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaIncidentCommentRepositoryAdapter implements IncidentCommentRepositoryPort {

  private final IncidentCommentSpringDataRepository repo;
  private final IncidentCommentJpaMapper mapper;

  public IncidentComment save(IncidentComment comment) {
    return mapper.toDomain(repo.save(mapper.toEntity(comment)));
  }

  public void delete(UUID commentId) {
    repo.deleteById(commentId);
  }

  public List<IncidentComment> findByIncidentId(UUID incidentId) {
    return repo.findByIncidentIdOrderByCreatedAtAsc(incidentId).stream()
        .map(mapper::toDomain)
        .toList();
  }
}
