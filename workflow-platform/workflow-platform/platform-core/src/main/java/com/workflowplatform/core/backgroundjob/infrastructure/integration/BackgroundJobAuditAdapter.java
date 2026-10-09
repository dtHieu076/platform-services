package com.workflowplatform.core.backgroundjob.infrastructure.integration;

import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobAuditPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class BackgroundJobAuditAdapter implements BackgroundJobAuditPort {
  public void record(String action, UUID jobId, String reason, String actorEmail) {}
}
