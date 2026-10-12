package com.workflowplatform.core.incident.dto.response;

import java.util.UUID;

public record RelatedJobResponse(
    UUID jobId, Long zeebeJobKey, String topicName, String status, String workerInstanceId) {}
