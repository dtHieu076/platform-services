package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(
    name = "services",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_services_env_name",
            columnNames = {"environment_id", "name"}),
    indexes = {
      @Index(name = "idx_services_env_status", columnList = "environment_id,status"),
      @Index(name = "idx_services_owner_team", columnList = "owner_team_id"),
      @Index(name = "idx_services_deleted_at", columnList = "deleted_at")
    })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceJpaEntity {

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "name", nullable = false)
  private String name;

  @Column(name = "display_name", nullable = false)
  private String displayName;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "owner_team_id")
  private UUID ownerTeamId;

  @Column(name = "status", nullable = false, length = 50)
  private String status;

  @Column(name = "communication_mode", nullable = false, length = 50)
  private String communicationMode;

  @Column(name = "kafka_command_topic")
  private String kafkaCommandTopic;

  @Column(name = "kafka_result_topic")
  private String kafkaResultTopic;

  @Column(name = "max_concurrent_tasks")
  private Integer maxConcurrentTasks;

  @Column(name = "max_tasks_per_second", precision = 10, scale = 2)
  private BigDecimal maxTasksPerSecond;

  @Column(name = "last_heartbeat_at")
  private Instant lastHeartbeatAt;

  @Column(name = "connection_status", nullable = false, length = 50)
  private String connectionStatus;

  @Column(name = "created_by")
  private UUID createdBy;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
