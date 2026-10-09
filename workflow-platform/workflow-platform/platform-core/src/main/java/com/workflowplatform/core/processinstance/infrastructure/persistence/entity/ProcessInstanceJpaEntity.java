package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "process_instances")
@Getter
@Setter
public class ProcessInstanceJpaEntity {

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

  @Column(nullable = false)
  private String status;

  @Column(name = "started_by_type", nullable = false)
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
  @Column(columnDefinition = "jsonb")
  private Map<String, Object> variables;
}
