package com.workflow_platform.core.task.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterWorkerResponse {
    private String workerId;
    private UUID serviceId;
    private String serviceName;
    private List<String> grantedTopics;
    private List<RejectedTopicInfo> rejectedTopics;
    private ZonedDateTime registeredAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RejectedTopicInfo {
        private String topicName;
        private String reason;
    }
}