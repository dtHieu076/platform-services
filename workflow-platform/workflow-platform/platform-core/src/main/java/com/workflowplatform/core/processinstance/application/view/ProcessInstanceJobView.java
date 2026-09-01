package com.workflowplatform.core.processinstance.application.view;

public record ProcessInstanceJobView(java.util.UUID jobId, Long zeebeJobKey, String topicName, String status, String workerInstanceId) {}
