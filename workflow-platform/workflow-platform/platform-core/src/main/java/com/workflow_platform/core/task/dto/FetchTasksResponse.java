package com.workflow_platform.core.task.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FetchTasksResponse {
    private List<LockedTaskInfo> tasks;
    private int fetchedCount;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LockedTaskInfo {
        private String taskId;
        private String topicName;
        private UUID processInstanceId;
        private String processKey;
        private String activityId;
        private String activityName;
        private Map<String, Object> variables;
        private ZonedDateTime lockExpiryTime;
        private int retryCount;
    }
}