package com.workflowplatform.core.usertask.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.usertask.entity.enums.UserTaskState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "user_task_projection")
@Getter
@Setter
@NoArgsConstructor
public class UserTaskEntity {

  private static final int ASSIGNEE_MAX_LENGTH = 255;
  private static final int FORM_KEY_MAX_LENGTH = 500;
  private static final int PRIORITY_MIN = 0;
  private static final int PRIORITY_MAX = 100;

  @Id private UUID id;

  @Column(name = "environment_id")
  private UUID environmentId;

  @Column(name = "zeebe_user_task_key")
  private Long zeebeUserTaskKey;

  @Column(name = "process_instance_id")
  private UUID processInstanceId;

  @Column(name = "element_instance_key")
  private Long elementInstanceKey;

  @Column(name = "bpmn_element_id")
  private String bpmnElementId;

  @Column(name = "bpmn_process_id")
  private String bpmnProcessId;

  @Column(name = "state")
  private String state;

  @Column(name = "assignee")
  private String assignee;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "candidate_groups", columnDefinition = "jsonb")
  private List<String> candidateGroups;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "candidate_users", columnDefinition = "jsonb")
  private List<String> candidateUsers;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variables", columnDefinition = "jsonb")
  private Map<String, Object> variables;

  @Column(name = "form_key")
  private String formKey;

  @Column(name = "priority")
  private Integer priority;

  @Column(name = "due_date")
  private Instant dueDate;

  @Column(name = "follow_up_date")
  private Instant followUpDate;

  @Column(name = "claimed_at")
  private Instant claimedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  /** Set bởi Zeebe export — không dùng @CreationTimestamp. */
  @Column(name = "created_at")
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private Instant updatedAt;

  @Column(name = "position", nullable = false)
  private long position;

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /** Assign task cho một assignee — từ ASSIGNED/CLAIMED. Throw nếu task đã COMPLETED. */
  public void assignTo(String nextAssignee, Instant now) {
    ensureNotCompleted();
    validateAssignee(nextAssignee, "USER_TASK_ASSIGNEE_REQUIRED");
    Objects.requireNonNull(now, "now");

    this.state = UserTaskState.CLAIMED.dbValue();
    this.assignee = nextAssignee;
    this.claimedAt = now;
  }

  /** Claim task — giống assignTo nhưng throw nếu đã có assignee. */
  public void claimBy(String claimer, Instant now) {
    ensureNotCompleted();
    if (this.assignee != null && !this.assignee.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "USER_TASK_ALREADY_CLAIMED");
    }
    validateAssignee(claimer, "USER_TASK_CLAIMER_REQUIRED");
    Objects.requireNonNull(now, "now");

    this.state = UserTaskState.CLAIMED.dbValue();
    this.assignee = claimer;
    this.claimedAt = now;
  }

  /** Unclaim task — reset về CREATED, xóa assignee. Throw nếu task chưa claim hoặc đã COMPLETED. */
  public void unclaim() {
    ensureNotCompleted();
    if (this.assignee == null || this.assignee.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "USER_TASK_NOT_CLAIMED");
    }

    this.state = UserTaskState.CREATED.dbValue();
    this.assignee = null;
    this.claimedAt = null;
  }

  /** Complete task — set state + variables + completedAt. Throw nếu task đã COMPLETED. */
  public void complete(Map<String, Object> nextVariables, Instant now) {
    ensureNotCompleted();
    Objects.requireNonNull(now, "now");

    this.state = UserTaskState.COMPLETED.dbValue();
    if (nextVariables != null && !nextVariables.isEmpty()) {
      this.variables = Map.copyOf(nextVariables);
    }
    this.completedAt = now;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public UserTaskState stateEnum() {
    return UserTaskState.from(this.state);
  }

  public boolean isCompleted() {
    return stateEnum().isCompleted();
  }

  public boolean isAssigned() {
    return this.assignee != null && !this.assignee.isBlank();
  }

  // ============================================================
  // INTERNAL VALIDATION
  // ============================================================

  private void ensureNotCompleted() {
    if (isCompleted()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "USER_TASK_ALREADY_COMPLETED");
    }
  }

  private void validateAssignee(String value, String errorMessage) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, errorMessage);
    }
    if (value.length() > ASSIGNEE_MAX_LENGTH) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Assignee must not exceed " + ASSIGNEE_MAX_LENGTH + " characters");
    }
  }
}
