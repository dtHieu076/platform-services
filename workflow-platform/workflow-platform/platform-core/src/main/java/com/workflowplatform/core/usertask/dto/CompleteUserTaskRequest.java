package com.workflowplatform.core.usertask.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompleteUserTaskRequest {
    private Map<String, Object> variables;
    private String action; // e.g. "approve" / "reject"
}