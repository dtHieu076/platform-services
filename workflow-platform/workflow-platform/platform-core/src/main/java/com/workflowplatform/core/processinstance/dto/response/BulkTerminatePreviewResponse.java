package com.workflowplatform.core.processinstance.dto.response;

public record BulkTerminatePreviewResponse(int matchedCount, boolean cappedByMaxLimit) {}
