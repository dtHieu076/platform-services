package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrateProcessDefinitionRequest {
    private Integer targetVersion;
    private List<ElementMapping> elementMapping;
    private InstanceFilter instanceFilter;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ElementMapping {
        private String fromElementId;
        private String toElementId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InstanceFilter {
        private List<UUID> instanceIds;
    }
}
