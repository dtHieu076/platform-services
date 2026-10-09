package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.BackgroundJobPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BackgroundJobAdapter implements BackgroundJobPort {
  public UUID enqueueBulkTerminate(UUID environmentId, String reason, UUID actorId) {
    return UUID.randomUUID();
  }
}
