package com.workflowplatform.core.usertask;

import com.workflowplatform.core.common.base.BaseEntity;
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
public class UserTaskEntity extends BaseEntity {

    @Column(name = "environment_id", nullable = false)
    private UUID environmentId;

    @Column(name = "zeebe_user_task_key", nullable = false, unique = true)
    private Long zeebeUserTaskKey;

    @Column(name = "process_instance_id", nullable = false)
    private UUID processInstanceId;

    @Column(name = "element_instance_key", nullable = false)
    private Long elementInstanceKey;

    @Column(name = "bpmn_element_id", nullable = false, length = 255)
    private String bpmnElementId;

    @Column(name = "bpmn_process_id", nullable = false, length = 255)
    private String bpmnProcessId;

    @Column(name = "state", nullable = false, length = 50)
    private String state;

    @Column(name = "assignee", length = 255)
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

    @Column(name = "form_key", length = 255)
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

    @Column(name = "position", nullable = false)
    private Long position;
}