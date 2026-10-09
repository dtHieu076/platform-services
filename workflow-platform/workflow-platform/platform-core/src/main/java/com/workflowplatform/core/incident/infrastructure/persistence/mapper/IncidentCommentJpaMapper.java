package com.workflowplatform.core.incident.infrastructure.persistence.mapper;

import com.workflowplatform.core.incident.domain.model.IncidentComment;
import com.workflowplatform.core.incident.domain.valueobject.*;
import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentCommentJpaEntity;
import org.springframework.stereotype.Component;

@Component
public final class IncidentCommentJpaMapper {

  public IncidentComment toDomain(IncidentCommentJpaEntity e) {
    return new IncidentComment(
        IncidentCommentId.of(e.getId()),
        IncidentId.of(e.getIncidentId()),
        CommentContent.of(e.getContent()),
        e.getCreatedBy(),
        e.getCreatedAt());
  }

  public IncidentCommentJpaEntity toEntity(IncidentComment d) {
    var e = new IncidentCommentJpaEntity();
    e.setId(d.id().value());
    e.setIncidentId(d.incidentId().value());
    e.setContent(d.content().value());
    e.setCreatedBy(d.createdBy());
    e.setCreatedAt(d.createdAt());
    return e;
  }
}
