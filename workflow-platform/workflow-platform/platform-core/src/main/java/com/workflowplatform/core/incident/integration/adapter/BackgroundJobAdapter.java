package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.BackgroundJobPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class BackgroundJobAdapter implements BackgroundJobPort {
  @Override
  public UUID enqueueBulkRetry(UUID environmentId, String note) {
    // Code cũ giữ nguyên — placeholder trả random UUID
    return UUID.randomUUID();
  }
}
