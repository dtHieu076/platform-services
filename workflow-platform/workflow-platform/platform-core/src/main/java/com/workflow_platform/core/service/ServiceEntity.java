package com.workflow_platform.core.service;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "services")
public class ServiceEntity extends BaseEntity {
    private UUID environmentId;
    private String name;
    private String displayName;
    private String description;
    private UUID ownerTeamId;
    private String status;
    private String communicationMode;
    private String kafkaCommandTopic;
    private String kafkaResultTopic;
    private Integer maxConcurrentTasks;
    private BigDecimal maxTasksPerSecond;
    private ZonedDateTime lastHeartbeatAt;
    private String connectionStatus;
    private UUID createdBy;
    private ZonedDateTime deletedAt;
}
