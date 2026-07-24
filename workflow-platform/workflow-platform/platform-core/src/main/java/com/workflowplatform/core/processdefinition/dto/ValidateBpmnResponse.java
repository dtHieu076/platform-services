package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidateBpmnResponse {
    private Boolean valid;
    private String bpmnProcessId;
    private List<ValidationIssue> errors;
    private List<ValidationIssue> warnings;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ValidationIssue {
        private String code;
        private String message;
        private Integer line;
        private String elementId;
    }
}
