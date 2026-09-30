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

    private Service(ServiceId id, UUID environmentId, ServiceName name, ServiceDisplayName displayName, ServiceDescription description,
                    UUID ownerTeamId, ServiceStatus status, CommunicationMode communicationMode, KafkaTopicName kafkaCommandTopic,
            KafkaTopicName kafkaResultTopic, MaxConcurrentTasks maxConcurrentTasks, MaxTasksPerSecond maxTasksPerSecond,
            Instant lastHeartbeatAt, ConnectionStatus connectionStatus, UUID createdBy, Instant deletedAt, Instant createdAt,
            Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.environmentId = Objects.requireNonNull(environmentId, "environmentId must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.displayName = Objects.requireNonNull(displayName, "displayName must not be null");
        this.description = Objects.requireNonNull(description, "description must not be null");
        this.ownerTeamId = Objects.requireNonNull(ownerTeamId, "ownerTeamId must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.communicationMode = Objects.requireNonNull(communicationMode, "communicationMode must not be null");
        this.maxConcurrentTasks = Objects.requireNonNull(maxConcurrentTasks, "maxConcurrentTasks must not be null");
        this.maxTasksPerSecond = Objects.requireNonNull(maxTasksPerSecond, "maxTasksPerSecond must not be null");
        this.connectionStatus = Objects.requireNonNull(connectionStatus, "connectionStatus must not be null");
        this.kafkaCommandTopic = kafkaCommandTopic;
        this.kafkaResultTopic = kafkaResultTopic;
        this.lastHeartbeatAt = lastHeartbeatAt;
        this.createdBy = createdBy;
        this.deletedAt = deletedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Service register(UUID environmentId, String serviceId, String displayName, String description, UUID ownerTeamId,
            String communicationMode, String kafkaCommandTopic, String kafkaResultTopic, Integer maxConcurrentTasks,
            BigDecimal maxTasksPerSecond, UUID actorId, Instant now) {
        Objects.requireNonNull(environmentId, "environmentId must not be null");
        Objects.requireNonNull(ownerTeamId, "ownerTeamId must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
        Objects.requireNonNull(now, "now must not be null");

        CommunicationMode mode = CommunicationMode.from(communicationMode);

        KafkaTopicName commandTopic = mode == CommunicationMode.KAFKA ? KafkaTopicName.of(kafkaCommandTopic) : null;

        KafkaTopicName resultTopic = mode == CommunicationMode.KAFKA ? KafkaTopicName.of(kafkaResultTopic) : null;

        return new Service(ServiceId.of(UUID.randomUUID()), environmentId, ServiceName.of(serviceId), ServiceDisplayName.of(displayName),
                ServiceDescription.of(description), ownerTeamId, ServiceStatus.INACTIVE, mode, commandTopic, resultTopic,
                MaxConcurrentTasks.of(maxConcurrentTasks), MaxTasksPerSecond.of(maxTasksPerSecond), null, ConnectionStatus.OFFLINE, actorId,
                null, now, now);
    }

    public static Service reconstitute(UUID id, UUID environmentId, String name, String displayName, String description, UUID ownerTeamId,
            String status, String communicationMode, String kafkaCommandTopic, String kafkaResultTopic, Integer maxConcurrentTasks,
            BigDecimal maxTasksPerSecond, Instant lastHeartbeatAt, String connectionStatus, UUID createdBy, Instant deletedAt,
            Instant createdAt, Instant updatedAt) {
        return new Service(ServiceId.of(id), environmentId, ServiceName.of(name), ServiceDisplayName.of(displayName),
                ServiceDescription.of(description), ownerTeamId, ServiceStatus.from(status), CommunicationMode.from(communicationMode),
                KafkaTopicName.of(kafkaCommandTopic), KafkaTopicName.of(kafkaResultTopic), MaxConcurrentTasks.of(maxConcurrentTasks),
                MaxTasksPerSecond.of(maxTasksPerSecond), lastHeartbeatAt, ConnectionStatus.from(connectionStatus), createdBy, deletedAt,
                createdAt, updatedAt);
    }

    public Service activate(Instant now) {
        return new Service(id, environmentId, name, displayName, description, ownerTeamId, ServiceStatus.ACTIVE, communicationMode,
                kafkaCommandTopic, kafkaResultTopic, maxConcurrentTasks, maxTasksPerSecond, lastHeartbeatAt, connectionStatus, createdBy,
                null, createdAt, now);
    }

    public Service deactivate(Instant now) {
        return new Service(id, environmentId, name, displayName, description, ownerTeamId, ServiceStatus.INACTIVE, communicationMode,
                kafkaCommandTopic, kafkaResultTopic, maxConcurrentTasks, maxTasksPerSecond, lastHeartbeatAt, ConnectionStatus.OFFLINE,
                createdBy, null, createdAt, now);
    }

    public Service delete(Instant now) {
        return new Service(id, environmentId, name, displayName, description, ownerTeamId, ServiceStatus.DELETED, communicationMode,
                kafkaCommandTopic, kafkaResultTopic, maxConcurrentTasks, maxTasksPerSecond, lastHeartbeatAt, ConnectionStatus.OFFLINE,
                createdBy, now, createdAt, now);
    }

    public Service heartbeat(Instant now) {
        return new Service(id, environmentId, name, displayName, description, ownerTeamId, status, communicationMode, kafkaCommandTopic,
                kafkaResultTopic, maxConcurrentTasks, maxTasksPerSecond, now, ConnectionStatus.ONLINE, createdBy, deletedAt, createdAt,
                now);
    }

    public Service update(String nextDisplayName, String nextDescription, UUID nextOwnerTeamId, Integer nextMaxConcurrentTasks,
            BigDecimal nextMaxTasksPerSecond, Instant now) {
        return new Service(id, environmentId, name, // Service ID bất biến
                ServiceDisplayName.of(nextDisplayName), ServiceDescription.of(nextDescription), nextOwnerTeamId, status, communicationMode,
                kafkaCommandTopic, kafkaResultTopic, MaxConcurrentTasks.of(nextMaxConcurrentTasks),
                MaxTasksPerSecond.of(nextMaxTasksPerSecond), lastHeartbeatAt, connectionStatus, createdBy, deletedAt, createdAt, now);
    }

    public ServiceId id() {
        return id;
    }

    public UUID environmentId() {
        return environmentId;
    }

    public ServiceName name() {
        return name;
    }

    public ServiceDisplayName displayName() {
        return displayName;
    }

    public ServiceDescription description() {
        return description;
    }

    public UUID ownerTeamId() {
        return ownerTeamId;
    }

    public ServiceStatus status() {
        return status;
    }

    public CommunicationMode communicationMode() {
        return communicationMode;
    }

    public KafkaTopicName kafkaCommandTopic() {
        return kafkaCommandTopic;
    }

    public KafkaTopicName kafkaResultTopic() {
        return kafkaResultTopic;
    }

    public MaxConcurrentTasks maxConcurrentTasks() {
        return maxConcurrentTasks;
    }

    public MaxTasksPerSecond maxTasksPerSecond() {
        return maxTasksPerSecond;
    }

    public Instant lastHeartbeatAt() {
        return lastHeartbeatAt;
    }

    public ConnectionStatus connectionStatus() {
        return connectionStatus;
    }

    public UUID createdBy() {
        return createdBy;
    }

    public Instant deletedAt() {
        return deletedAt;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
