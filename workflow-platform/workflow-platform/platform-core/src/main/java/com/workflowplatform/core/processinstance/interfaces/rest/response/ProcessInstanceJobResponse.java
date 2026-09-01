package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstanceJobResponse(java.util.UUID jobId, Long zeebeJobKey, String topicName, String status, String workerInstanceId) {}
