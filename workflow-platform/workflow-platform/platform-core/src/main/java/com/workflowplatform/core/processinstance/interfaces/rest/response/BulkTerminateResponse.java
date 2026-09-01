package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record BulkTerminateResponse(String mode, Integer matchedCount, Integer affectedCount, java.util.UUID backgroundJobId) {}
