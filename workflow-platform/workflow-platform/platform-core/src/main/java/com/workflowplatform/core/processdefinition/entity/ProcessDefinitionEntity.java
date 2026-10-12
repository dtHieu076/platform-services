package com.workflowplatform.core.processdefinition.entity;

import com.workflowplatform.core.processdefinition.entity.enums.ProcessDefinitionStatus;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "process_definitions")
@Getter
@Setter
@NoArgsConstructor
public class ProcessDefinitionEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "bpmn_process_id", nullable = false, length = 255)
  private String bpmnProcessId;

  @Column(name = "name", nullable = false)
  private String name;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "owner_team_id")
  private UUID ownerTeamId;

  @Column(name = "status", nullable = false, length = 50)
  private String status;

  @Column(name = "latest_version", nullable = false)
  private int latestVersion;

  @Column(name = "created_by")
  private UUID createdBy;

  @Column(name = "archived_at")
  private Instant archivedAt;

  @Column(name = "archived_by")
  private UUID archivedBy;

  @Column(name = "archived_reason", columnDefinition = "TEXT")
  private String archivedReason;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static ProcessDefinitionEntity createNew(
      UUID environmentId,
      String bpmnProcessId,
      String name,
      String description,
      UUID ownerTeamId,
      UUID createdBy,
      Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(bpmnProcessId, "bpmnProcessId");
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(now, "now");

    ProcessDefinitionEntity entity = new ProcessDefinitionEntity();
    entity.setId(UUID.randomUUID());
    entity.setEnvironmentId(environmentId);
    entity.setBpmnProcessId(bpmnProcessId);
    entity.setName(name);
    entity.setDescription(description);
    entity.setOwnerTeamId(ownerTeamId);
    entity.setStatus(ProcessDefinitionStatus.ACTIVE.dbValue());
    entity.setLatestVersion(1);
    entity.setCreatedBy(createdBy);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void suspend() {
    ensureNotArchived();
    if (statusEnum().isSuspended()) {
      throw BusinessException.of(
          ErrorCode.PROCESS_ALREADY_SUSPENDED, "Process definition is already suspended");
    }
    this.status = ProcessDefinitionStatus.SUSPENDED.dbValue();
  }

  public void activate() {
    ensureNotArchived();
    if (statusEnum().isActive()) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Process definition is already active");
    }
    this.status = ProcessDefinitionStatus.ACTIVE.dbValue();
  }

  public void archive(UUID actorId, String reason, Instant now) {
    ensureNotArchived();
    validateArchiveReason(reason);
    this.status = ProcessDefinitionStatus.ARCHIVED.dbValue();
    this.archivedBy = actorId;
    this.archivedReason = reason.trim();
    this.archivedAt = now;
  }

  public void unarchive() {
    if (!statusEnum().isArchived()) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Process definition is not in archived status");
    }
    this.status = ProcessDefinitionStatus.ACTIVE.dbValue();
    this.archivedAt = null;
    this.archivedBy = null;
    this.archivedReason = null;
  }

  public void bumpVersion() {
    ensureNotArchived();
    this.latestVersion = this.latestVersion + 1;
  }

  public void updateMetadata(String nextDescription) {
    ensureNotArchived();
    this.description = nextDescription;
  }

  public void changeOwner(UUID nextOwnerTeamId) {
    ensureNotArchived();
    this.ownerTeamId = nextOwnerTeamId;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public ProcessDefinitionStatus statusEnum() {
    return ProcessDefinitionStatus.from(this.status);
  }

  public boolean isArchived() {
    return statusEnum().isArchived();
  }

  public boolean isActive() {
    return statusEnum().isActive();
  }

  public boolean isSuspended() {
    return statusEnum().isSuspended();
  }

  // ============================================================
  // INTERNAL VALIDATION
  // ============================================================

  private void ensureNotArchived() {
    if (isArchived()) {
      throw BusinessException.of(
          ErrorCode.PROCESS_ARCHIVED,
          "Process definition is archived and cannot be modified directly");
    }
  }

  private void validateArchiveReason(String reason) {
    // Archive reason length được kiểm tra ở service vì min-length phụ thuộc
    // vào force flag (HTTP concern). Entity chỉ đảm bảo reason không blank.
    if (reason == null || reason.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Archive reason is required");
    }
  }
}
