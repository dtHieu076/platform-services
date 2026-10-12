package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.integration.ProcessDefinitionAuditPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Adapter audit cho module processdefinition.
 *
 * <p>Code cũ là no-op (không wire với AuditLogWriter) — giữ nguyên để không đổi behavior. TODO:
 * wire với AuditLogWriter khi có yêu cầu mới.
 */
@Component
public class ProcessDefinitionAuditAdapter implements ProcessDefinitionAuditPort {

  @Override
  public void deployed(UUID actorId, UUID processDefinitionId, int versionNumber) {}

  @Override
  public void suspended(UUID actorId, UUID processDefinitionId, String reason) {}

  @Override
  public void activated(UUID actorId, UUID processDefinitionId, String reason) {}

  @Override
  public void archived(UUID actorId, UUID processDefinitionId, String reason) {}

  @Override
  public void unarchived(UUID actorId, UUID processDefinitionId, String reason) {}

  @Override
  public void ownerChanged(UUID actorId, UUID processDefinitionId, UUID ownerTeamId) {}

  @Override
  public void metadataUpdated(UUID actorId, UUID processDefinitionId) {}

  @Override
  public void migrationRequested(UUID actorId, UUID processDefinitionId, int targetVersion) {}

  @Override
  public void validated(UUID actorId, String bpmnProcessId, boolean valid) {}
}
