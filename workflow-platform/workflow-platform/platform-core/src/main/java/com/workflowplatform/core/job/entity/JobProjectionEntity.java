package com.workflowplatform.core.job.entity;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Read model cho JOB — projection từ RocksDB.
 *
 * <p>Bảng này KHÔNG nằm trong write path. Nó được ghi bất đồng bộ bởi {@code ProjectionWorker} từ
 * outbox. Các service đọc từ đây cho UI/query.
 */
@Entity
@Table(name = "job_projection")
@Getter
@Setter
@NoArgsConstructor
public class JobProjectionEntity {

  @Id
  @Column(name = "zeebe_key", nullable = false)
  private Long zeebeKey;

  @Column(name = "intent", length = 50)
  private String intent;

  @Column(name = "status", nullable = false, length = 30)
  private String status;

  @Column(name = "worker", length = 255)
  private String worker;

  @Column(name = "worker_instance_id", length = 255)
  private String workerInstanceId;

  @Column(name = "locked_by_service_id")
  private UUID lockedByServiceId;

  @Column(name = "locked_by_service_name", length = 255)
  private String lockedByServiceName;

  @Column(name = "lock_expiry_time")
  private Instant lockExpiryTime;

  @Column(name = "retries", nullable = false)
  private Integer retries = 0;

  @Column(name = "retry_count", nullable = false)
  private Integer retryCount = 0;

  @Column(name = "retry_remaining")
  private Integer retryRemaining;

  @Column(name = "error_code", length = 100)
  private String errorCode;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @Column(name = "error_details", columnDefinition = "TEXT")
  private String errorDetails;

  @Column(name = "process_instance_key")
  private Long processInstanceKey;

  @Column(name = "process_instance_id")
  private UUID processInstanceId;

  @Column(name = "process_key", length = 64)
  private String processKey;

  @Column(name = "business_key", length = 255)
  private String businessKey;

  @Column(name = "process_definition_id")
  private UUID processDefinitionId;

  @Column(name = "element_instance_key")
  private Long elementInstanceKey;

  @Column(name = "element_id", length = 255)
  private String elementId;

  @Column(name = "element_name", length = 255)
  private String elementName;

  @Column(name = "topic_id")
  private UUID topicId;

  @Column(name = "topic_name", length = 255)
  private String topicName;

  @Column(name = "bpmn_process_id", length = 255)
  private String bpmnProcessId;

  @Column(name = "created_at")
  private Instant createdAt;

  @Column(name = "activated_at")
  private Instant activatedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "failed_at")
  private Instant failedAt;

  @Column(name = "canceled_at")
  private Instant canceledAt;

  @Column(name = "processing_duration_ms")
  private Integer processingDurationMs;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variables", columnDefinition = "jsonb")
  private Map<String, Object> variables;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "projected_at", nullable = false)
  private Instant projectedAt;

  public String effectiveElementId() {
    return elementId != null ? elementId : bpmnProcessId;
  }
}
