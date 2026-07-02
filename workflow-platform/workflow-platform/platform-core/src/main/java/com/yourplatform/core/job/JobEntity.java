package com.yourplatform.core.job;

import com.yourplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * UC-24, UC-32, UC-59..UC-66. Renamed from Camunda 7's external_tasks. zeebe_job_key
 * replaces camunda_task_id. Zeebe has no native "extend lock" â€” UpdateJobTimeoutCommand
 * (Zeebe 8.x) serves the same purpose as Camunda 7's extendLock.
 */
@Getter
@Setter
@Entity
@Table(name = "jobs")
public class JobEntity extends BaseEntity {

    @Column(name = "zeebe_job_key", nullable = false, unique = true)
    private Long zeebeJobKey;

    @Column(name = "process_instance_id")
    private UUID processInstanceId;

    @Column(name = "element_instance_key")
    private Long elementInstanceKey;

    @Column(name = "topic_id")
    private UUID topicId;

    @Column(name = "activity_id", nullable = false)
    private String activityId;

    @Column(name = "activity_name")
    private String activityName;

    @Column(name = "status", nullable = false, length = 50)
    private String status; // pending/locked/completed/failed/bpmn_error_thrown

    @Column(name = "locked_by_service_id")
    private UUID lockedByServiceId;

    @Column(name = "lock_expiry_time")
    private Instant lockExpiryTime; // = ActivatedJob.deadline

    @Column(name = "worker_instance_id", length = 255)
    private String workerInstanceId;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "retry_remaining")
    private Integer retryRemaining;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "error_details", columnDefinition = "TEXT")
    private String errorDetails;

    @Column(name = "error_code", length = 100)
    private String errorCode; // BPMN Error code (UC-63)

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "processing_duration_ms")
    private Integer processingDurationMs;
}
