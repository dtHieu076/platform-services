package com.workflowplatform.core.job.infrastructure.persistence.entity;

import com.workflowplatform.core.platform.persistence.base.BaseEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "jobs")
public class JobJpaEntity extends BaseEntity {

  @Column(name = "environment_id")
  private UUID environmentId;

  @Column(name = "zeebe_job_key")
  private Long zeebeJobKey;

  @Column(name = "topic_id")
  private UUID topicId;

  @Column(name = "topic_name")
  private String topicName;

  @Column(name = "process_definition_id")
  private UUID processDefinitionId;

  @Column(name = "process_instance_id")
  private UUID processInstanceId;

  @Column(name = "process_key")
  private String processKey;

  @Column(name = "business_key")
  private String businessKey;

  @Column(name = "element_instance_key")
  private Long elementInstanceKey;

  @Column(name = "element_id")
  private String elementId;

  @Column(name = "activity_id")
  private String activityId;

  @Column(name = "element_name")
  private String elementName;

  @Column(name = "status")
  private String status;

  @Column(name = "locked_by_service_id")
  private UUID lockedByServiceId;

  @Column(name = "locked_by_service_name")
  private String lockedByServiceName;

  @Column(name = "worker_instance_id")
  private String workerInstanceId;

  @Column(name = "lock_expiry_time")
  private Instant lockExpiryTime;

  @Column(name = "retry_count")
  private Integer retryCount;

  @Column(name = "retry_remaining")
  private Integer retryRemaining;

  @Column(name = "processing_duration_ms")
  private Integer processingDurationMs;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @Column(name = "error_details", columnDefinition = "TEXT")
  private String errorDetails;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variables", columnDefinition = "jsonb")
  private Map<String, Object> variables;

  @Column(name = "created_at")
  private Instant createdAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "position", nullable = false)
  private long position;

  /** Helper domain: trả về elementId, fallback sang activityId nếu null. */
  public String effectiveElementId() {
    return elementId != null ? elementId : activityId;
  }
}
