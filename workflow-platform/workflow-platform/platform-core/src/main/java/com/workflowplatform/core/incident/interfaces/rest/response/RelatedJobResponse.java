package com.workflowplatform.core.incident.interfaces.rest.response;

public record RelatedJobResponse(java.util.UUID jobId, Long zeebeJobKey, String topicName, String status, String workerInstanceId) {}
