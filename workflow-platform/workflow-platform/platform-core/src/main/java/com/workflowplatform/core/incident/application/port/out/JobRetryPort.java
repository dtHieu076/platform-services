package com.workflowplatform.core.incident.application.port.out;

public interface JobRetryPort { void retryJob(java.util.UUID jobId, String note); }
