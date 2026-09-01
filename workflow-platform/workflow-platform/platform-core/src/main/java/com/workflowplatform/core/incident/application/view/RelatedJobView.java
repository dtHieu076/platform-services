package com.workflowplatform.core.incident.application.view;

public record RelatedJobView(java.util.UUID jobId, Long zeebeJobKey, String topicName, String status, String workerInstanceId) {}
