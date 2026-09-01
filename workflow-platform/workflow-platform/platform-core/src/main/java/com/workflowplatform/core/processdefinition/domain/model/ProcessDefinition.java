package com.workflowplatform.core.processdefinition.domain.model;

import com.workflowplatform.core.processdefinition.domain.valueobject.*;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate Root: Định nghĩa quy trình nghiệp vụ (Process Definition).
 * Quản lý vòng đời trạng thái bất biến (ACTIVE -> SUSPENDED / ARCHIVED).
 */
public final class ProcessDefinition {
    private final ProcessDefinitionId id;
    private final EnvironmentId environmentId;
    private final BpmnProcessId bpmnProcessId;
    private final ProcessDefinitionName name;
    private final ProcessDescription description;
    private final OwnerTeamId ownerTeamId;
    private final ProcessDefinitionStatus status;
    private final VersionNumber latestVersion;
    private final UUID createdBy;
    private final Instant archivedAt;
    private final UUID archivedBy;
    private final String archivedReason;
    private final Instant createdAt;
    private final Instant updatedAt;

    private ProcessDefinition(
            ProcessDefinitionId id,
            EnvironmentId environmentId,
            BpmnProcessId bpmnProcessId,
            ProcessDefinitionName name,
            ProcessDescription description,
            OwnerTeamId ownerTeamId,
            ProcessDefinitionStatus status,
            VersionNumber latestVersion,
            UUID createdBy,
            Instant archivedAt,
            UUID archivedBy,
            String archivedReason,
            Instant createdAt,
            Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.environmentId = Objects.requireNonNull(environmentId, "environmentId");
        this.bpmnProcessId = Objects.requireNonNull(bpmnProcessId, "bpmnProcessId");
        this.name = Objects.requireNonNull(name, "name");
        this.description = description == null ? ProcessDescription.of(null) : description;
        this.ownerTeamId = ownerTeamId;
        this.status = Objects.requireNonNull(status, "status");
        this.latestVersion = Objects.requireNonNull(latestVersion, "latestVersion");
        this.createdBy = createdBy;
        this.archivedAt = archivedAt;
        this.archivedBy = archivedBy;
        this.archivedReason = archivedReason;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static ProcessDefinition createNew(
            UUID environmentId,
            String bpmnProcessId,
            String name,
            String description,
            UUID ownerTeamId,
            UUID createdBy,
            Instant now) {
        return new ProcessDefinition(
                ProcessDefinitionId.of(UUID.randomUUID()),
                EnvironmentId.of(environmentId),
                BpmnProcessId.of(bpmnProcessId),
                ProcessDefinitionName.of(name),
                ProcessDescription.of(description),
                ownerTeamId == null ? null : OwnerTeamId.of(ownerTeamId),
                ProcessDefinitionStatus.ACTIVE,
                VersionNumber.of(1),
                createdBy,
                null,
                null,
                null,
                now,
                now);
    }

    public static ProcessDefinition reconstitute(
            UUID id,
            UUID environmentId,
            String bpmnProcessId,
            String name,
            String description,
            UUID ownerTeamId,
            String status,
            int latestVersion,
            UUID createdBy,
            Instant archivedAt,
            UUID archivedBy,
            String archivedReason,
            Instant createdAt,
            Instant updatedAt) {
        return new ProcessDefinition(
                ProcessDefinitionId.of(id),
                EnvironmentId.of(environmentId),
                BpmnProcessId.of(bpmnProcessId),
                ProcessDefinitionName.of(name),
                ProcessDescription.of(description),
                ownerTeamId == null ? null : OwnerTeamId.of(ownerTeamId),
                ProcessDefinitionStatus.from(status),
                VersionNumber.of(latestVersion),
                createdBy,
                archivedAt,
                archivedBy,
                archivedReason,
                createdAt,
                updatedAt);
    }

    public ProcessDefinition suspend(Instant now) {
        ensureNotArchived();
        return new ProcessDefinition(
                id, environmentId, bpmnProcessId, name, description, ownerTeamId,
                ProcessDefinitionStatus.SUSPENDED, latestVersion, createdBy,
                archivedAt, archivedBy, archivedReason, createdAt, now);
    }

    public ProcessDefinition activate(Instant now) {
        ensureNotArchived();
        return new ProcessDefinition(
                id, environmentId, bpmnProcessId, name, description, ownerTeamId,
                ProcessDefinitionStatus.ACTIVE, latestVersion, createdBy,
                archivedAt, archivedBy, archivedReason, createdAt, now);
    }

    public ProcessDefinition archive(UUID actorId, String reason, Instant now) {
        ensureNotArchived();
        return new ProcessDefinition(
                id, environmentId, bpmnProcessId, name, description, ownerTeamId,
                ProcessDefinitionStatus.ARCHIVED, latestVersion, createdBy,
                now, actorId, ArchiveReason.of(reason).value(), createdAt, now);
    }

    public ProcessDefinition unarchive(Instant now) {
        if (!status.archived()) {
            return this;
        }
        return new ProcessDefinition(
                id, environmentId, bpmnProcessId, name, description, ownerTeamId,
                ProcessDefinitionStatus.ACTIVE, latestVersion, createdBy,
                null, null, null, createdAt, now);
    }

    public ProcessDefinition bumpVersion(Instant now) {
        ensureNotArchived();
        return new ProcessDefinition(
                id, environmentId, bpmnProcessId, name, description, ownerTeamId,
                status, VersionNumber.of(latestVersion.value() + 1), createdBy,
                archivedAt, archivedBy, archivedReason, createdAt, now);
    }

    public ProcessDefinition updateMetadata(String nextDescription, Instant now) {
        ensureNotArchived();
        return new ProcessDefinition(
                id, environmentId, bpmnProcessId, name, ProcessDescription.of(nextDescription), ownerTeamId,
                status, latestVersion, createdBy, archivedAt, archivedBy, archivedReason, createdAt, now);
    }

    public ProcessDefinition changeOwner(UUID nextOwnerTeamId, Instant now) {
        ensureNotArchived();
        return new ProcessDefinition(
                id, environmentId, bpmnProcessId, name, description,
                nextOwnerTeamId == null ? null : OwnerTeamId.of(nextOwnerTeamId),
                status, latestVersion, createdBy, archivedAt, archivedBy, archivedReason, createdAt, now);
    }

    private void ensureNotArchived() {
        if (status.archived()) {
            throw BusinessException.of(
                    ErrorCode.PROCESS_ARCHIVED,
                    "Process definition is archived and cannot be modified directly.");
        }
    }

    public ProcessDefinitionId id() {
        return id;
    }

    public EnvironmentId environmentId() {
        return environmentId;
    }

    public BpmnProcessId bpmnProcessId() {
        return bpmnProcessId;
    }

    public ProcessDefinitionName name() {
        return name;
    }

    public ProcessDescription description() {
        return description;
    }

    public OwnerTeamId ownerTeamId() {
        return ownerTeamId;
    }

    public ProcessDefinitionStatus status() {
        return status;
    }

    public VersionNumber latestVersion() {
        return latestVersion;
    }

    public UUID createdBy() {
        return createdBy;
    }

    public Instant archivedAt() {
        return archivedAt;
    }

    public UUID archivedBy() {
        return archivedBy;
    }

    public String archivedReason() {
        return archivedReason;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}