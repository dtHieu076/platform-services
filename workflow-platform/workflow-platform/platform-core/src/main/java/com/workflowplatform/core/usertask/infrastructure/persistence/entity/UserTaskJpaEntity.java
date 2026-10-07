package com.workflowplatform.core.usertask.infrastructure.persistence.entity;

import com.workflowplatform.core.platform.persistence.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "user_tasks")
public class UserTaskJpaEntity extends BaseEntity {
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

  @Column(name = "created_at")
  private Instant createdAt;

  @Column(name = "position", nullable = false)
  private long position;

  public long getPosition() {
    return position;
  }

  public void setPosition(long position) {
    this.position = position;
  }
}
