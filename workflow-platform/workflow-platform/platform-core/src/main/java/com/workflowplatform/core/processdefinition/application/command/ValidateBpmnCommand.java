package com.workflowplatform.core.processdefinition.application.command;

import java.util.Objects;
import java.util.UUID;

/**
 * Command chứa dữ liệu đầu vào cho Use Case kiểm tra BPMN (Dry-run).
 */
public record ValidateBpmnCommand(
        String bpmnContent,
        String fileName,
        UUID actorId
) {
    public ValidateBpmnCommand {
        Objects.requireNonNull(bpmnContent, "bpmnContent is required");
        fileName = (fileName == null || fileName.isBlank()) ? "process.bpmn" : fileName.trim();
    }
}