package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record BulkTerminatePreviewResponse(int matchedCount, boolean cappedByMaxLimit) {}
