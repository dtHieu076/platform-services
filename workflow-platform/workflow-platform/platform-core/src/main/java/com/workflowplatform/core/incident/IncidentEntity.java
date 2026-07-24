package com.workflowplatform.core.incident;

import com.workflowplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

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
    private UUID jobId;

    @Column(name = "topic_id")
    private UUID topicId;

    @Column(name = "element_instance_key")
    private Long elementInstanceKey;

    @Column(name = "incident_type", nullable = false, length = 100)
    private String incidentType;

    @Column(name = "incident_message", columnDefinition = "TEXT")
    private String incidentMessage;

    @Column(name = "status", nullable = false, length = 50)
    private String status;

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

    @Column(name = "position", nullable = false)
    private Long position = 0L;
}
