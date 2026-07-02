package com.yourplatform.core.job.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobResponse {
    private UUID id;
    private Long zeebeJobKey;
    private String topicName;
    private UUID processInstanceId;
    private String processKey;
    private String businessKey;
    private String elementId;
    private String elementName;
    private String status;
    private String lockedByServiceName;
    private OffsetDateTime lockExpiryTime;
    private Integer retryCount;
    private Integer retryRemaining;
    private Integer processingDurationMs;
    private String errorMessage;
    private OffsetDateTime createdAt;
    private OffsetDateTime completedAt;
}
