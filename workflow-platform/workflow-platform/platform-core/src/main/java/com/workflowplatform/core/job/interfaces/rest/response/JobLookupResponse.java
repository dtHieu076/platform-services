package com.workflowplatform.core.job.interfaces.rest.response;

import java.util.UUID;

public record JobLookupResponse(
    UUID id,
    Long zeebeJobKey,
    String topicName,
    UUID processInstanceId,
    String status,
    String elementId,
    String elementName) {
}
