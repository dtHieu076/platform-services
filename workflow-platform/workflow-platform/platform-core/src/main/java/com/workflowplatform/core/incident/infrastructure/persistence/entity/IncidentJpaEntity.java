package com.workflowplatform.core.incident.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "incidents")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncidentJpaEntity {

  @Id private UUID id;

  @Column(name = "zeebe_incident_key")
  private Long zeebeIncidentKey;

  @Column(name = "process_instance_id", nullable = false)
  private UUID processInstanceId;

  @Column(name = "process_definition_id")
  private UUID processDefinitionId;

  @Column(name = "topic_id")
  private UUID topicId;

  @Column(name = "job_id")
  private UUID jobId;

  @Column(name = "zeebe_job_key")
  private Long zeebeJobKey;

  @Column(name = "element_instance_key")
  private Long elementInstanceKey;

  @Column(name = "element_id")
  private String elementId;

  @Column(name = "incident_type")
  private String incidentType;

  @Column(name = "incident_message", columnDefinition = "TEXT")
  private String incidentMessage;

  @Column(nullable = false)
  private String status;

  @Column(name = "retry_attempts")
  private Integer retryAttempts;

  @Column(name = "last_retry_at")
  private Instant lastRetryAt;

  @Column(name = "resolved_at")
  private Instant resolvedAt;

  @Column(name = "resolved_by")
  private UUID resolvedBy;

  @Column(name = "resolution_note", columnDefinition = "TEXT")
  private String resolutionNote;

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "position", nullable = false)
  private long position;
}
