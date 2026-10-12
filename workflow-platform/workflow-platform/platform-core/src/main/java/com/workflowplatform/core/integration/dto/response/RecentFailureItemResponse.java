package com.workflowplatform.core.integration.dto.response;

import java.time.Instant;
import java.util.UUID;

public record RecentFailureItemResponse(
    UUID jobId,
    Long zeebeJobKey,
    String topicName,
    UUID processInstanceId,
    String elementId,
    String elementName,
    String errorMessage,
    Instant completedAt) {}
