package com.workflowplatform.core.processinstance.integration.adapter;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.workflowplatform.core.processinstance.integration.port.BackgroundJobPort;

@Component
@RequiredArgsConstructor
public class BackgroundJobAdapter implements BackgroundJobPort {

  @Override
  public UUID enqueueBulkTerminate(UUID environmentId, String reason, UUID actorId) {
    // Code cũ giữ nguyên — placeholder trả random UUID
    return UUID.randomUUID();
  }
}
