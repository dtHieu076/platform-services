package com.workflowplatform.core.job.application.view;

import java.util.UUID;

public record JobLookupView(
    UUID id,
    Long zeebeJobKey,
    String topicName,
    UUID processInstanceId,
    String status,
    String elementId,
    String elementName) {
}
