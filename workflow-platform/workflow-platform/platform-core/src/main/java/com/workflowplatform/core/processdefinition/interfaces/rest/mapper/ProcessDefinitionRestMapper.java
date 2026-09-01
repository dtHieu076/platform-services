package com.workflowplatform.core.processdefinition.interfaces.rest.mapper;

import com.workflowplatform.core.processdefinition.application.command.*;
import com.workflowplatform.core.processdefinition.application.view.*;
import com.workflowplatform.core.processdefinition.interfaces.rest.request.*;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.*;

import java.util.UUID;

public final class ProcessDefinitionRestMapper {

    public DeployProcessDefinitionCommand toCommand(
            UUID environmentId,
            String bpmnContent,
            String fileName,
            DeployProcessDefinitionRequest r,
            UUID actorId) {
        return new DeployProcessDefinitionCommand(
                environmentId,
                bpmnContent,
                fileName,
                r.deploySource(),
                r.migrationPolicy(),
                r.ownerTeamId(),
                actorId,
                r.changeSummary());
    }

    public ValidateBpmnCommand toCommand(ValidateBpmnRequest r, UUID actorId) {
        return new ValidateBpmnCommand(r.bpmnContent(), r.fileName(), actorId);
    }

    public SuspendProcessDefinitionCommand toCommand(UUID id, SuspendProcessDefinitionRequest r, UUID actorId) {
        return new SuspendProcessDefinitionCommand(id, r.suspendRunningInstances(), r.reason(), actorId);
    }

    public ActivateProcessDefinitionCommand toCommand(UUID id, ActivateProcessDefinitionRequest r, UUID actorId) {
        return new ActivateProcessDefinitionCommand(id, r.reason(), actorId);
    }

    public ArchiveProcessDefinitionCommand toCommand(UUID id, ArchiveProcessDefinitionRequest r, UUID actorId) {
        return new ArchiveProcessDefinitionCommand(id, r.force(), r.reason(), actorId);
    }

    public UnarchiveProcessDefinitionCommand toCommand(UUID id, UnarchiveProcessDefinitionRequest r, UUID actorId) {
        return new UnarchiveProcessDefinitionCommand(id, r.reason(), actorId);
    }

    public ChangeProcessOwnerCommand toCommand(UUID id, ChangeOwnerRequest r, UUID actorId) {
        return new ChangeProcessOwnerCommand(id, r.ownerTeamId(), actorId);
    }

    public UpdateProcessMetadataCommand toCommand(UUID id, UpdateMetadataRequest r, UUID actorId) {
        return new UpdateProcessMetadataCommand(id, r.description(), r.tags(), actorId);
    }

    public MigrateProcessDefinitionCommand toCommand(UUID id, MigrateProcessDefinitionRequest r, UUID actorId) {
        return new MigrateProcessDefinitionCommand(id, r.targetVersion(), r.confirmed(), r.reason(), actorId);
    }

    public ValidateBpmnResponse toResponse(ValidateBpmnView v) {
        return new ValidateBpmnResponse(v.valid(), v.bpmnProcessId(), v.errors(), v.warnings());
    }

    public ProcessDefinitionResponse toResponse(ProcessDefinitionView v) {
        return new ProcessDefinitionResponse(
                v.id(),
                v.bpmnProcessId(),
                v.name(),
                v.description(),
                v.status(),
                v.latestVersion(),
                v.ownerTeamId(),
                v.ownerTeamName(),
                v.tags(),
                v.runningInstanceCount(),
                v.openIncidentCount(),
                v.createdAt(),
                v.updatedAt());
    }

    public ProcessDefinitionVersionResponse toResponse(ProcessDefinitionVersionView v) {
        return new ProcessDefinitionVersionResponse(
                v.versionNumber(),
                v.zeebeDeploymentKey(),
                v.zeebeProcessDefinitionKey(),
                v.deploySource(),
                v.deployedBy(),
                v.deployedByName(),
                v.deployedAt(),
                v.changeSummary(),
                v.bpmnContent());
    }

    public ProcessDefinitionDetailResponse toResponse(ProcessDefinitionDetailView v) {
        return new ProcessDefinitionDetailResponse(
                v.id(),
                v.bpmnProcessId(),
                v.name(),
                v.description(),
                v.status(),
                v.latestVersion(),
                v.ownerTeamId(),
                v.ownerTeamName(),
                v.tags(),
                v.versions().stream().map(this::toResponse).toList(),
                v.runningInstanceCount(),
                v.openIncidentCount(),
                v.createdAt(),
                v.updatedAt());
    }

    public ProcessDefinitionPageResponse toResponse(ProcessDefinitionPageView v) {
        return new ProcessDefinitionPageResponse(
                v.items().stream().map(this::toResponse).toList(),
                v.totalItems(),
                v.page(),
                v.pageSize());
    }

    public ProcessDefinitionLookupResponse toResponse(ProcessDefinitionLookupView v) {
        return new ProcessDefinitionLookupResponse(
                v.processDefinitionId(),
                v.processKey(),
                v.processName(),
                v.latestVersion(),
                v.ownerTeamName());
    }
}