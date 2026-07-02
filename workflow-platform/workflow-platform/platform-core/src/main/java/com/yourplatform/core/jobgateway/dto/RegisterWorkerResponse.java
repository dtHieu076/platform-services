package com.yourplatform.core.jobgateway.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private List<RejectedTopic> rejectedTopics;
    private OffsetDateTime registeredAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RejectedTopic {
        private String topicName;
        private String reason;
    }
}
