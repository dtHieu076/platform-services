package com.workflowplatform.core.incident.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "incident_comments")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncidentCommentJpaEntity {

  @Id private UUID id;

  @Column(name = "incident_id", nullable = false)
  private UUID incidentId;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String content;

  @Column(name = "created_by", nullable = false)
  private UUID createdBy;

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
