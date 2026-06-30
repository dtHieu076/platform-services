package com.workflow_platform.core.processdefinition.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidateBpmnResponse {
    private boolean valid;
    private String processKey;
    private List<ValidationError> errors;
    private List<ValidationWarning> warnings;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ValidationError {
        private String code;
        private String message;
        private Integer line;
        private String elementId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ValidationWarning {
        private String code;
        private String message;
        private String elementId;
    }
}