package com.workflow_platform.core.processdefinition.dto;

import lombok.*;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrateProcessInstanceRequest {
    @NotNull(message = "Target version is required")
    private Integer targetVersion;
    private List<ActivityMapping> activityMapping;
    private InstanceFilter instanceFilter;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityMapping {
        private String fromActivityId;
        private String toActivityId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InstanceFilter {
        private List<UUID> instanceIds;
    }
}