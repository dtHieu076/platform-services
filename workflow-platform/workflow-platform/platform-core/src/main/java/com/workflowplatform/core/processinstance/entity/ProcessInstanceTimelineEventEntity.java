package com.workflowplatform.core.processinstance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "process_instance_timeline_events")
@Getter
@Setter
@NoArgsConstructor
public class ProcessInstanceTimelineEventEntity {

  @Id private UUID id;

  @Column(name = "process_instance_id", nullable = false)
  private UUID processInstanceId;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Column(name = "zeebe_position")
  private Long zeebePosition;

  @Column(name = "event_type", nullable = false, length = 64)
  private String eventType;

  @Column(name = "source", nullable = false, length = 16)
  private String source;

  @Column(name = "actor_type", length = 16)
  private String actorType;

  @Column(name = "actor_id")
  private UUID actorId;

  @Column(name = "worker_instance_id", length = 255)
  private String workerInstanceId;

  @Column(name = "worker_service_id")
  private UUID workerServiceId;

  @Column(name = "worker_service_name", length = 255)
  private String workerServiceName;

  @Column(name = "element_id", length = 255)
  private String elementId;

  @Column(name = "element_name", length = 255)
  private String elementName;

  @Column(name = "element_instance_key")
  private Long elementInstanceKey;

  @Column(name = "job_key")
  private Long jobKey;

  @Column(name = "topic_name", length = 255)
  private String topicName;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variables_received", columnDefinition = "jsonb")
  private Map<String, Object> variablesReceived;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variables_emitted", columnDefinition = "jsonb")
  private Map<String, Object> variablesEmitted;

  @Column(name = "error_code", length = 255)
  private String errorCode;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @Column(name = "duration_ms")
  private Integer durationMs;

  @Column(name = "correlation_id", length = 255)
  private String correlationId;

  @Column(name = "request_id", length = 255)
  private String requestId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "metadata", columnDefinition = "jsonb")
  private Map<String, Object> metadata;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
