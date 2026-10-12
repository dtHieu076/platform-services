package com.workflowplatform.core.processinstance.integration.port;

import java.util.UUID;

/**
 * Cross-module: enqueue background job cho bulk terminate. Sẽ chuyển sang service của module
 * backgroundjob khi module đó refactor.
 */
public interface BackgroundJobPort {

  UUID enqueueBulkTerminate(UUID environmentId, String reason, UUID actorId);
}
