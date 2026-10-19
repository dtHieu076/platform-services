package com.workflowplatform.core.processinstance.entity;

import com.workflowplatform.core.processinstance.entity.enums.ProcessInstanceStatus;
import com.workflowplatform.core.processinstance.entity.enums.StartedByType;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "process_instance_projection")
@Getter
@Setter
@NoArgsConstructor
public class ProcessInstanceEntity {

  public static final String STATUS_PLACEHOLDER = "placeholder";
  private static final int MAX_TERMINATE_REASON_LENGTH = 2000;
  private static final int MIN_TERMINATE_REASON_LENGTH = 10;
  private static final String INSTANCE_ID_NAMESPACE = "process-instance:";

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "process_definition_id", nullable = false)
  private UUID processDefinitionId;

  @Column(name = "process_version", nullable = false)
  private int processVersion;

  @Column(name = "process_key", nullable = false)
  private String processKey;

  @Column(name = "business_key")
  private String businessKey;

  @Column(name = "zeebe_process_instance_key", nullable = false, unique = true)
  private Long zeebeProcessInstanceKey;

  @Column(name = "status", nullable = false, length = 50)
  private String status;

  @Column(name = "started_by_type", nullable = false, length = 50)
  private String startedByType;

  @Column(name = "started_by_user_id")
  private UUID startedByUserId;

  @Column(name = "started_by_service_id")
  private UUID startedByServiceId;

  @Column(name = "start_time", nullable = false)
  private Instant startTime;

  @Column(name = "end_time")
  private Instant endTime;

  @Column(name = "terminate_reason", columnDefinition = "TEXT")
  private String terminateReason;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variables", columnDefinition = "jsonb")
  private Map<String, Object> variables;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // NEW: projected_at — bắt buộc bởi V55 (NOT NULL)
  // Command path (JPA) ghi trực tiếp read model nên phải set giá trị này
  // mỗi khi INSERT/UPDATE, đồng nhất với ProjectionWriter (SQL upsert
  // cũng set projected_at = now()).
  // ============================================================

  @Column(name = "projected_at", nullable = false)
  private Instant projectedAt;

  @PrePersist
  @PreUpdate
  void touchProjectedAt() {
    this.projectedAt = Instant.now();
  }

  /** UUID xác định (deterministic) từ zeebeProcessInstanceKey. */
  public static UUID deterministicId(long zeebeProcessInstanceKey) {
    return UUID.nameUUIDFromBytes(
        (INSTANCE_ID_NAMESPACE + zeebeProcessInstanceKey).getBytes(StandardCharsets.UTF_8));
  }

  // ============================================================
  // FACTORY
  // ============================================================

  public static ProcessInstanceEntity create(
      UUID environmentId,
      UUID processDefinitionId,
      int processVersion,
      String processKey,
      String businessKey,
      Long zeebeProcessInstanceKey,
      StartedByType startedByType,
      UUID startedByUserId,
      UUID startedByServiceId,
      Map<String, Object> variables,
      Instant now) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    Objects.requireNonNull(processKey, "processKey");
    Objects.requireNonNull(zeebeProcessInstanceKey, "zeebeProcessInstanceKey");
    Objects.requireNonNull(startedByType, "startedByType");
    Objects.requireNonNull(now, "now");

    ProcessInstanceEntity entity = new ProcessInstanceEntity();
    entity.setId(deterministicId(zeebeProcessInstanceKey));
    entity.setEnvironmentId(environmentId);
    entity.setProcessDefinitionId(processDefinitionId);
    entity.setProcessVersion(processVersion);
    entity.setProcessKey(processKey);
    entity.setBusinessKey(businessKey);
    entity.setZeebeProcessInstanceKey(zeebeProcessInstanceKey);
    entity.setStatus(ProcessInstanceStatus.RUNNING.dbValue());
    entity.setStartedByType(startedByType.dbValue());
    entity.setStartedByUserId(startedByUserId);
    entity.setStartedByServiceId(startedByServiceId);
    entity.setStartTime(now);
    entity.setVariables(variables == null ? Map.of() : Map.copyOf(variables));
    // projectedAt để @PrePersist xử lý
    return entity;
  }

  public static ProcessInstanceEntity createPlaceholder(
      Long zeebeProcessInstanceKey,
      UUID environmentId,
      String processKey,
      UUID processDefinitionId,
      int processVersion,
      Instant now) {

    Objects.requireNonNull(zeebeProcessInstanceKey, "zeebeProcessInstanceKey");
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    Objects.requireNonNull(now, "now");

    ProcessInstanceEntity entity = new ProcessInstanceEntity();
    entity.setId(deterministicId(zeebeProcessInstanceKey));
    entity.setEnvironmentId(environmentId);
    entity.setZeebeProcessInstanceKey(zeebeProcessInstanceKey);
    entity.setProcessKey(processKey);
    entity.setProcessDefinitionId(processDefinitionId);
    entity.setProcessVersion(processVersion);
    entity.setStatus(STATUS_PLACEHOLDER);
    entity.setStartedByType(StartedByType.SYSTEM.dbValue());
    entity.setStartTime(now);
    entity.setVariables(Map.of());
    // projectedAt để @PrePersist xử lý
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void suspend() {
    ensureNotEnded();
    this.status = ProcessInstanceStatus.SUSPENDED.dbValue();
  }

  public void resume() {
    if (!statusEnum().isSuspended()) {
      throw BusinessException.of(
          ErrorCode.INSTANCE_NOT_RUNNING, "Only suspended instances can be resumed");
    }
    this.status = ProcessInstanceStatus.RUNNING.dbValue();
  }

  public boolean isPlaceholder() {
    return STATUS_PLACEHOLDER.equalsIgnoreCase(this.status);
  }

  /**
   * Enrich placeholder bằng thông tin đầy đủ từ REST start(). Chuyển status từ placeholder →
   * running.
   */
  public void enrichFromStart(
      UUID environmentId,
      UUID processDefinitionId,
      int processVersion,
      String processKey,
      String businessKey,
      StartedByType startedByType,
      UUID startedByUserId,
      UUID startedByServiceId,
      Map<String, Object> variables) {

    if (!isPlaceholder()) {
      throw new IllegalStateException(
          "Cannot enrich non-placeholder instance: current status=" + this.status);
    }

    this.environmentId = environmentId;
    this.processDefinitionId = processDefinitionId;
    this.processVersion = processVersion;
    this.processKey = processKey;
    this.businessKey = businessKey;
    this.startedByType = startedByType.dbValue();
    this.startedByUserId = startedByUserId;
    this.startedByServiceId = startedByServiceId;
    this.variables = variables == null ? Map.of() : Map.copyOf(variables);
    this.status = ProcessInstanceStatus.RUNNING.dbValue();
  }

  /** Đánh dấu instance có incident mở. Idempotent, không đổi nếu đã ended. */
  public void markIncident() {
    if (isEnded()) return;
    if (statusEnum() == ProcessInstanceStatus.INCIDENT) return;
    this.status = ProcessInstanceStatus.INCIDENT.dbValue();
  }

  /** Phục hồi về RUNNING khi hết incident. Idempotent, chỉ áp dụng nếu đang INCIDENT. */
  public void markRecoveredFromIncident() {
    if (statusEnum() != ProcessInstanceStatus.INCIDENT) return;
    this.status = ProcessInstanceStatus.RUNNING.dbValue();
  }

  public void terminate(String reason, Instant now) {
    ensureNotEnded();
    validateTerminateReason(reason);
    Objects.requireNonNull(now, "now");

    this.status = ProcessInstanceStatus.TERMINATED.dbValue();
    this.terminateReason = reason.trim();
    this.endTime = now;
  }

  public void complete(Instant now) {
    if (statusEnum().isEnded()) {
      return;
    }
    Objects.requireNonNull(now, "now");
    this.status = ProcessInstanceStatus.COMPLETED.dbValue();
    this.endTime = now;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public boolean isEnded() {
    return statusEnum().isEnded();
  }

  public ProcessInstanceStatus statusEnum() {
    return ProcessInstanceStatus.from(this.status);
  }

  // ============================================================
  // INTERNAL VALIDATION
  // ============================================================

  private void ensureNotEnded() {
    if (isEnded()) {
      throw BusinessException.of(
          ErrorCode.INSTANCE_ALREADY_ENDED, "Process instance has already ended");
    }
  }

  private void validateTerminateReason(String reason) {
    if (reason == null || reason.trim().length() < MIN_TERMINATE_REASON_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Terminate reason must be at least " + MIN_TERMINATE_REASON_LENGTH + " characters");
    }
    if (reason.length() > MAX_TERMINATE_REASON_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Terminate reason must not exceed " + MAX_TERMINATE_REASON_LENGTH + " characters");
    }
  }
}
