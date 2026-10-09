package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.BackgroundJobPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class BackgroundJobAdapter implements BackgroundJobPort {
  public UUID enqueueBulkRetry(UUID environmentId, String note) {
    return UUID.randomUUID();
  }
}
