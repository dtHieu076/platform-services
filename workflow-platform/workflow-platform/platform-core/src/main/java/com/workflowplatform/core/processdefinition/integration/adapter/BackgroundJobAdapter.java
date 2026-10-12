package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.integration.BackgroundJobPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class BackgroundJobAdapter implements BackgroundJobPort {

  @Override
  public UUID enqueueMigration(
      UUID processDefinitionId, int targetVersion, String reason, UUID actorId) {
    // Code cũ giữ nguyên — placeholder trả random UUID
    return UUID.randomUUID();
  }
}
