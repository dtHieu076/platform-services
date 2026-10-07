package com.workflowplatform.core.processinstance.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record ProcessInstanceJobResponse(
    UUID jobId,
    Long zeebeJobKey,
    String topicName,
    UUID processInstanceId,
    String elementId,
    String elementName,
    String status,
    UUID lockedByServiceId,
    String lockedByServiceName,
    String workerInstanceId,
    Instant lockExpiryTime,
    Integer retryRemaining,
    Instant createdAt) {}
