package com.workflowplatform.core.incident.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "incidents")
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

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "position", nullable = false)
  private long position;

  public long getPosition() {
    return position;
  }

  public void setPosition(long position) {
    this.position = position;
  }

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public Long getZeebeIncidentKey() {
    return zeebeIncidentKey;
  }

  public void setZeebeIncidentKey(Long zeebeIncidentKey) {
    this.zeebeIncidentKey = zeebeIncidentKey;
  }

  public UUID getProcessInstanceId() {
    return processInstanceId;
  }

  public void setProcessInstanceId(UUID processInstanceId) {
    this.processInstanceId = processInstanceId;
  }

  public UUID getProcessDefinitionId() {
    return processDefinitionId;
  }

  public void setProcessDefinitionId(UUID processDefinitionId) {
    this.processDefinitionId = processDefinitionId;
  }

  public UUID getTopicId() {
    return topicId;
  }

  public void setTopicId(UUID topicId) {
    this.topicId = topicId;
  }

  public UUID getJobId() {
    return jobId;
  }

  public void setJobId(UUID jobId) {
    this.jobId = jobId;
  }

  public Long getZeebeJobKey() {
    return zeebeJobKey;
  }

  public void setZeebeJobKey(Long zeebeJobKey) {
    this.zeebeJobKey = zeebeJobKey;
  }

  public Long getElementInstanceKey() {
    return elementInstanceKey;
  }

  public void setElementInstanceKey(Long elementInstanceKey) {
    this.elementInstanceKey = elementInstanceKey;
  }

  public String getElementId() {
    return elementId;
  }

  public void setElementId(String elementId) {
    this.elementId = elementId;
  }

  public String getIncidentType() {
    return incidentType;
  }

  public void setIncidentType(String incidentType) {
    this.incidentType = incidentType;
  }

  public String getIncidentMessage() {
    return incidentMessage;
  }

  public void setIncidentMessage(String incidentMessage) {
    this.incidentMessage = incidentMessage;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Integer getRetryAttempts() {
    return retryAttempts;
  }

  public void setRetryAttempts(Integer retryAttempts) {
    this.retryAttempts = retryAttempts;
  }

  public Instant getLastRetryAt() {
    return lastRetryAt;
  }

  public void setLastRetryAt(Instant lastRetryAt) {
    this.lastRetryAt = lastRetryAt;
  }

  public Instant getResolvedAt() {
    return resolvedAt;
  }

  public void setResolvedAt(Instant resolvedAt) {
    this.resolvedAt = resolvedAt;
  }

  public UUID getResolvedBy() {
    return resolvedBy;
  }

  public void setResolvedBy(UUID resolvedBy) {
    this.resolvedBy = resolvedBy;
  }

  public String getResolutionNote() {
    return resolutionNote;
  }

  public void setResolutionNote(String resolutionNote) {
    this.resolutionNote = resolutionNote;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }
}
