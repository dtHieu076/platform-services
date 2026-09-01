package com.workflowplatform.core.processdefinition.application.query;

import java.util.Objects;
import java.util.UUID;

/* Query DTO: Yêu cầu tải thông tin và chuỗi BPMN XML của một version lịch sử cụ thể. */
public record GetProcessDefinitionVersionQuery(
        UUID processDefinitionId,
        int versionNumber) {
    public GetProcessDefinitionVersionQuery {
        Objects.requireNonNull(processDefinitionId, "processDefinitionId is required");
        if (versionNumber < 1) {
            throw new IllegalArgumentException("versionNumber must be positive");
        }
    }
}