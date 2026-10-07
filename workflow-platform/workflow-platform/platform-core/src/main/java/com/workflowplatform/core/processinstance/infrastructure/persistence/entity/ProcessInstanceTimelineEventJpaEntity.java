package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "process_instance_timeline_events")
public class ProcessInstanceTimelineEventJpaEntity {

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

  // getters/setters
  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public UUID getProcessInstanceId() {
    return processInstanceId;
  }

  public void setProcessInstanceId(UUID v) {
    this.processInstanceId = v;
  }

  public UUID getEnvironmentId() {
    return environmentId;
  }

  public void setEnvironmentId(UUID v) {
    this.environmentId = v;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  public void setOccurredAt(Instant v) {
    this.occurredAt = v;
  }

  public Long getZeebePosition() {
    return zeebePosition;
  }

  public void setZeebePosition(Long v) {
    this.zeebePosition = v;
  }

  public String getEventType() {
    return eventType;
  }

  public void setEventType(String v) {
    this.eventType = v;
  }

  public String getSource() {
    return source;
  }

  public void setSource(String v) {
    this.source = v;
  }

  public String getActorType() {
    return actorType;
  }

  public void setActorType(String v) {
    this.actorType = v;
  }

  public UUID getActorId() {
    return actorId;
  }

  public void setActorId(UUID v) {
    this.actorId = v;
  }

  public String getWorkerInstanceId() {
    return workerInstanceId;
  }

  public void setWorkerInstanceId(String v) {
    this.workerInstanceId = v;
  }

  public UUID getWorkerServiceId() {
    return workerServiceId;
  }

  public void setWorkerServiceId(UUID v) {
    this.workerServiceId = v;
  }

  public String getWorkerServiceName() {
    return workerServiceName;
  }

  public void setWorkerServiceName(String v) {
    this.workerServiceName = v;
  }

  public String getElementId() {
    return elementId;
  }

  public void setElementId(String v) {
    this.elementId = v;
  }

  public String getElementName() {
    return elementName;
  }

  public void setElementName(String v) {
    this.elementName = v;
  }

  public Long getElementInstanceKey() {
    return elementInstanceKey;
  }

  public void setElementInstanceKey(Long v) {
    this.elementInstanceKey = v;
  }

  public Long getJobKey() {
    return jobKey;
  }

  public void setJobKey(Long v) {
    this.jobKey = v;
  }

  public String getTopicName() {
    return topicName;
  }

  public void setTopicName(String v) {
    this.topicName = v;
  }

  public Map<String, Object> getVariablesReceived() {
    return variablesReceived;
  }

  public void setVariablesReceived(Map<String, Object> v) {
    this.variablesReceived = v;
  }

  public Map<String, Object> getVariablesEmitted() {
    return variablesEmitted;
  }

  public void setVariablesEmitted(Map<String, Object> v) {
    this.variablesEmitted = v;
  }

  public String getErrorCode() {
    return errorCode;
  }

  public void setErrorCode(String v) {
    this.errorCode = v;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public void setErrorMessage(String v) {
    this.errorMessage = v;
  }

  public Integer getDurationMs() {
    return durationMs;
  }

  public void setDurationMs(Integer v) {
    this.durationMs = v;
  }

  public String getCorrelationId() {
    return correlationId;
  }

  public void setCorrelationId(String v) {
    this.correlationId = v;
  }

  public String getRequestId() {
    return requestId;
  }

  public void setRequestId(String v) {
    this.requestId = v;
  }

  public Map<String, Object> getMetadata() {
    return metadata;
  }

  public void setMetadata(Map<String, Object> v) {
    this.metadata = v;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant v) {
    this.createdAt = v;
  }
}
