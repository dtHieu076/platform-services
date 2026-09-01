package com.workflowplatform.core.processinstance.application.view;

public record BulkTerminateResultView(String mode, Integer matchedCount, Integer affectedCount, java.util.UUID backgroundJobId) {}
