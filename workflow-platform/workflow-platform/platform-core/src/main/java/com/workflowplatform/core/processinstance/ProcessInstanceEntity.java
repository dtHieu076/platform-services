package com.workflowplatform.core.processinstance;

import com.workflowplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "process_instances")
public class ProcessInstanceEntity extends BaseEntity {

    @Column(name = "environment_id", nullable = false)
    private UUID environmentId;

    @Column(name = "zeebe_process_instance_key", nullable = false, unique = true)
    private Long zeebeProcessInstanceKey;

    @Column(name = "process_definition_id", nullable = false)
    private UUID processDefinitionId;

    @Column(name = "process_version", nullable = false)
    private int processVersion;

    @Column(name = "status", nullable = false, length = 50)
    private String status;

    @Column(name = "started_by_type", nullable = false, length = 50)
    private String startedByType;

    @Column(name = "started_by_user_id")
    private UUID startedByUserId;

    @Column(name = "started_by_service_id")
    private UUID startedByServiceId;

    @Column(name = "started_by_external_key", length = 255)
    private String startedByExternalKey;

    @Column(name = "business_key", length = 255)
    private String businessKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "initial_variables", columnDefinition = "jsonb")
    private Map<String, Object> initialVariables;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time")
    private Instant endTime;

    @Column(name = "terminate_reason", columnDefinition = "TEXT")
    private String terminateReason;

    @Column(name = "terminated_by")
    private UUID terminatedBy;

    @Column(name = "position", nullable = false)
    private Long position = 0L;
}
