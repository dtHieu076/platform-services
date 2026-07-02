package com.yourplatform.core.integration;

import com.yourplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * UC-33..UC-40. communication_mode is the channel between Platform Job Gateway and the
 * satellite service â€” unrelated to how Platform talks to Zeebe (always internal gRPC).
 */
@Getter
@Setter
@Entity
@Table(name = "services", uniqueConstraints = @jakarta.persistence.UniqueConstraint(
        columnNames = {"environment_id", "name"}))
public class ServiceEntity extends BaseEntity {

    @Column(name = "environment_id", nullable = false)
    private UUID environmentId;

    @Column(name = "name", nullable = false)
    private String name; // slug

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "owner_team_id")
    private UUID ownerTeamId;

    @Column(name = "status", nullable = false, length = 50)
    private String status = "inactive"; // inactive/active/suspended

    @Column(name = "communication_mode", nullable = false, length = 50)
    private String communicationMode = "rest_polling"; // rest_polling/kafka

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
    private String connectionStatus = "offline"; // online/offline

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
