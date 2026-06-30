package com.workflow_platform.core.processdefinition.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BpmnDiffResponse {
    private int fromVersion;
    private int toVersion;
    private List<ActivityInfo> addedActivities;
    private List<ActivityInfo> removedActivities;
    private List<ActivityChangeInfo> modifiedActivities;
    private List<SequenceFlowChangeInfo> sequenceFlowChanges;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityInfo {
        private String activityId;
        private String name;
        private String type;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityChangeInfo {
        private String activityId;
        private String field;
        private String oldValue;
        private String newValue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SequenceFlowChangeInfo {
        private String changeType;
        private String fromActivityId;
        private String toActivityId;
        private String condition;
    }
}