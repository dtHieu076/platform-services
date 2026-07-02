package com.yourplatform.core.incident;

import com.yourplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * UC-25..UC-29. incident_type stores Zeebe's native errorType (JOB_NO_RETRIES,
 * IO_MAPPING_ERROR, UNHANDLED_ERROR_EVENT, CONDITION_ERROR, EXTRACT_VALUE_ERROR,
 * EXECUTION_LISTENER_NO_RETRIES, FORM_NOT_FOUND, ...) â€” replaces Camunda 7's free-form values.
 */
@Getter
@Setter
@Entity
@Table(name = "incidents")
public class IncidentEntity extends BaseEntity {

    @Column(name = "zeebe_incident_key", nullable = false, unique = true)
    private Long zeebeIncidentKey;

    @Column(name = "process_instance_id")
    private UUID processInstanceId;

    @Column(name = "job_id")
    private UUID jobId; // NULL if incident isn't job-linked (e.g. IO_MAPPING_ERROR)

    @Column(name = "topic_id")
    private UUID topicId;

    @Column(name = "element_instance_key")
    private Long elementInstanceKey;

    @Column(name = "incident_type", nullable = false, length = 100)
    private String incidentType;

    @Column(name = "incident_message", columnDefinition = "TEXT")
    private String incidentMessage;

    @Column(name = "status", nullable = false, length = 50)
    private String status; // open/resolved

    @Column(name = "retry_attempts", nullable = false)
    private int retryAttempts = 0;

    @Column(name = "last_retry_at")
    private Instant lastRetryAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolved_by")
    private UUID resolvedBy;

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    private String resolutionNote;
}
