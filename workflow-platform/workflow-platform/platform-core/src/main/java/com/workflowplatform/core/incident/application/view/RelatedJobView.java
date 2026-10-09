package com.workflowplatform.core.incident.application.view;

import java.util.UUID;

public record RelatedJobView(
    UUID jobId, Long zeebeJobKey, String topicName, String status, String workerInstanceId) {}
