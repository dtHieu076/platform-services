package com.workflowplatform.core.job.dto;

import lombok.*;
import java.time.Instant;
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
    private Instant lockExpiryTime;
    private Integer retryCount;
    private Integer retryRemaining;
    private Integer processingDurationMs;
    private String errorMessage;
    private Instant createdAt;
    private Instant completedAt;
}
