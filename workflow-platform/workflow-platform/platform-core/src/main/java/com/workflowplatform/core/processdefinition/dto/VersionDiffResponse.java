package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VersionDiffResponse {
    private Integer fromVersion;
    private Integer toVersion;
    private List<ElementInfo> addedElements;
    private List<ElementInfo> removedElements;
    private List<ModifiedElement> modifiedElements;
    private List<SequenceFlowChange> sequenceFlowChanges;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ElementInfo {
        private String elementId;
        private String name;
        private String type;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModifiedElement {
        private String elementId;
        private String field;
        private Object oldValue;
        private Object newValue;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SequenceFlowChange {
        private String changeType; // added | removed
        private String from;
        private String to;
        private String condition;
    }
}
