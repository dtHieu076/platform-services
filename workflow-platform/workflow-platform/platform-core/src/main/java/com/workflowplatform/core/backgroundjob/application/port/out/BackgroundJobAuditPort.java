package com.workflowplatform.core.backgroundjob.application.port.out;

import java.util.UUID;

public interface BackgroundJobAuditPort {
    void record(String action, UUID jobId, String reason, String actorEmail);
}
