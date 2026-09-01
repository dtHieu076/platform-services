package com.workflowplatform.core.integration.domain.model;

import com.workflowplatform.core.integration.domain.valueobject.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain Aggregate Root đại diện cho Service vệ tinh.
 * Thiết kế theo nguyên lý Bất biến (Immutable - Copy on Write).
 */
public final class Service {
    private final ServiceId id;
    private final UUID environmentId;
    private final ServiceName name;
    private final ServiceDisplayName displayName;
    private final ServiceDescription description;
    private final UUID ownerTeamId;
    private final ServiceStatus status;
    private final CommunicationMode communicationMode;
    private final KafkaTopicName kafkaCommandTopic;
    private final KafkaTopicName kafkaResultTopic;
    private final MaxConcurrentTasks maxConcurrentTasks;
    private final MaxTasksPerSecond maxTasksPerSecond;
    private final Instant lastHeartbeatAt;
    private final ConnectionStatus connectionStatus;
    private final UUID createdBy;
    private final Instant deletedAt;
    private final Instant createdAt;
    private final Instant updatedAt;

    private Service(
            ServiceId id,
            UUID environmentId,
            ServiceName name,
            ServiceDisplayName displayName,
            ServiceDescription description,
            UUID ownerTeamId,
            ServiceStatus status,
            CommunicationMode communicationMode,
            KafkaTopicName kafkaCommandTopic,
            KafkaTopicName kafkaResultTopic,
            MaxConcurrentTasks maxConcurrentTasks,
            MaxTasksPerSecond maxTasksPerSecond,
            Instant lastHeartbeatAt,
            ConnectionStatus connectionStatus,
            UUID createdBy,
            Instant deletedAt,
            Instant createdAt,
            Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.environmentId = Objects.requireNonNull(environmentId, "environmentId must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.displayName = Objects.requireNonNull(displayName, "displayName must not be null");
        this.description = description;
        this.ownerTeamId = ownerTeamId;
        this.status = status == null ? ServiceStatus.INACTIVE : status;
        this.communicationMode = communicationMode == null ? CommunicationMode.REST_POLLING : communicationMode;
        this.kafkaCommandTopic = kafkaCommandTopic;
        this.kafkaResultTopic = kafkaResultTopic;
        this.maxConcurrentTasks = maxConcurrentTasks;
        this.maxTasksPerSecond = maxTasksPerSecond;
        this.lastHeartbeatAt = lastHeartbeatAt;
        this.connectionStatus = connectionStatus == null ? ConnectionStatus.OFFLINE : connectionStatus;
        this.createdBy = createdBy;
        this.deletedAt = deletedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Service register(
            UUID environmentId,
            String name,
            String displayName,
            String description,
            UUID ownerTeamId,
            String communicationMode,
            String kafkaCommandTopic,
            String kafkaResultTopic,
            Integer maxConcurrentTasks,
            BigDecimal maxTasksPerSecond,
            UUID actorId,
            Instant now) {
        return new Service(
                ServiceId.of(UUID.randomUUID()),
                environmentId,
                ServiceName.of(name),
                ServiceDisplayName.of(displayName),
                ServiceDescription.of(description),
                ownerTeamId,
                ServiceStatus.INACTIVE, // Cưỡng chế trạng thái ban đầu là INACTIVE (UC-SM-01 S16)
                CommunicationMode.from(communicationMode),
                KafkaTopicName.of(kafkaCommandTopic),
                KafkaTopicName.of(kafkaResultTopic),
                MaxConcurrentTasks.of(maxConcurrentTasks),
                MaxTasksPerSecond.of(maxTasksPerSecond),
                null,
                ConnectionStatus.OFFLINE,
                actorId,
                null,
                now,
                now
        );
    }

    public static Service reconstitute(
            UUID id,
            UUID environmentId,
            String name,
            String displayName,
            String description,
            UUID ownerTeamId,
            String status,
            String communicationMode,
            String kafkaCommandTopic,
            String kafkaResultTopic,
            Integer maxConcurrentTasks,
            BigDecimal maxTasksPerSecond,
            Instant lastHeartbeatAt,
            String connectionStatus,
            UUID createdBy,
            Instant deletedAt,
            Instant createdAt,
            Instant updatedAt) {
        return new Service(
                ServiceId.of(id),
                environmentId,
                ServiceName.of(name),
                ServiceDisplayName.of(displayName),
                ServiceDescription.of(description),
                ownerTeamId,
                ServiceStatus.from(status),
                CommunicationMode.from(communicationMode),
                KafkaTopicName.of(kafkaCommandTopic),
                KafkaTopicName.of(kafkaResultTopic),
                MaxConcurrentTasks.of(maxConcurrentTasks),
                MaxTasksPerSecond.of(maxTasksPerSecond),
                lastHeartbeatAt,
                ConnectionStatus.from(connectionStatus),
                createdBy,
                deletedAt,
                createdAt,
                updatedAt
        );
    }

    public Service activate(Instant now) {
        return new Service(id, environmentId, name, displayName, description, ownerTeamId,
                ServiceStatus.ACTIVE, communicationMode, kafkaCommandTopic, kafkaResultTopic,
                maxConcurrentTasks, maxTasksPerSecond, lastHeartbeatAt, connectionStatus, createdBy, null, createdAt, now);
    }

    public Service deactivate(Instant now) {
        return new Service(id, environmentId, name, displayName, description, ownerTeamId,
                ServiceStatus.INACTIVE, communicationMode, kafkaCommandTopic, kafkaResultTopic,
                maxConcurrentTasks, maxTasksPerSecond, lastHeartbeatAt, ConnectionStatus.OFFLINE, createdBy, null, createdAt, now);
    }

    public Service delete(Instant now) {
        return new Service(id, environmentId, name, displayName, description, ownerTeamId,
                ServiceStatus.DELETED, communicationMode, kafkaCommandTopic, kafkaResultTopic,
                maxConcurrentTasks, maxTasksPerSecond, lastHeartbeatAt, ConnectionStatus.OFFLINE, createdBy, now, createdAt, now);
    }

    public Service heartbeat(Instant now) {
        return new Service(id, environmentId, name, displayName, description, ownerTeamId,
                status, communicationMode, kafkaCommandTopic, kafkaResultTopic,
                maxConcurrentTasks, maxTasksPerSecond, now, ConnectionStatus.ONLINE, createdBy, deletedAt, createdAt, now);
    }

    public Service update(
            String nextDisplayName,
            String nextDescription,
            UUID nextOwnerTeamId,
            Integer nextMaxConcurrentTasks,
            BigDecimal nextMaxTasksPerSecond,
            Instant now) {
        return new Service(
                id,
                environmentId,
                name, // Service ID bất biến
                ServiceDisplayName.of(nextDisplayName),
                ServiceDescription.of(nextDescription),
                nextOwnerTeamId,
                status,
                communicationMode,
                kafkaCommandTopic,
                kafkaResultTopic,
                MaxConcurrentTasks.of(nextMaxConcurrentTasks),
                MaxTasksPerSecond.of(nextMaxTasksPerSecond),
                lastHeartbeatAt,
                connectionStatus,
                createdBy,
                deletedAt,
                createdAt,
                now
        );
    }

    public ServiceId id() { return id; }
    public UUID environmentId() { return environmentId; }
    public ServiceName name() { return name; }
    public ServiceDisplayName displayName() { return displayName; }
    public ServiceDescription description() { return description; }
    public UUID ownerTeamId() { return ownerTeamId; }
    public ServiceStatus status() { return status; }
    public CommunicationMode communicationMode() { return communicationMode; }
    public KafkaTopicName kafkaCommandTopic() { return kafkaCommandTopic; }
    public KafkaTopicName kafkaResultTopic() { return kafkaResultTopic; }
    public MaxConcurrentTasks maxConcurrentTasks() { return maxConcurrentTasks; }
    public MaxTasksPerSecond maxTasksPerSecond() { return maxTasksPerSecond; }
    public Instant lastHeartbeatAt() { return lastHeartbeatAt; }
    public ConnectionStatus connectionStatus() { return connectionStatus; }
    public UUID createdBy() { return createdBy; }
    public Instant deletedAt() { return deletedAt; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
}
