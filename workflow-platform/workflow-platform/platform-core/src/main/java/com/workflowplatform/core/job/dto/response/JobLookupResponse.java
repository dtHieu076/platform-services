package com.workflowplatform.core.job.dto.response;

import java.util.UUID;

public record JobLookupResponse(
    Long id,
    Long zeebeJobKey,
    String topicName,
    UUID processInstanceId,
    String status,
    String elementId,
    String elementName) {}
