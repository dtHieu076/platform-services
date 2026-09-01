package com.workflowplatform.core.processinstance.application.port.out;

public interface BackgroundJobPort {
    java.util.UUID enqueueBulkTerminate(java.util.UUID environmentId, String reason, java.util.UUID actorId);
}
