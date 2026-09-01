package com.workflowplatform.core.processdefinition.application.command;

import java.util.Objects;
import java.util.UUID;

/**
 * Command chứa đầy đủ dữ liệu để triển khai mới hoặc nâng cấp version cho
 * Process Definition.
 */
public record DeployProcessDefinitionCommand(
        UUID environmentId,
        String bpmnContent,
        String fileName,
        String deploySource,
        String migrationPolicy,
        UUID ownerTeamId,
        UUID actorId,
        String changeSummary) {
    public DeployProcessDefinitionCommand {
        Objects.requireNonNull(environmentId, "environmentId is required");
        Objects.requireNonNull(bpmnContent, "bpmnContent is required");
        fileName = (fileName == null || fileName.isBlank()) ? "process.bpmn" : fileName.trim();
        deploySource = (deploySource == null || deploySource.isBlank()) ? "MANUAL" : deploySource.trim();
        migrationPolicy = (migrationPolicy == null || migrationPolicy.isBlank()) ? "KEEP_OLD" : migrationPolicy.trim();
    }
}