package com.workflowplatform.core.systemconfig.infrastructure.audit;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigAuditPort;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class SystemConfigAuditAdapter implements SystemConfigAuditPort {
  private final AuditLogWriter auditLogWriter;

  @Override
  public void record(
      UUID environmentId,
      String action,
      String resourceId,
      Map<String, Object> beforeState,
      Map<String, Object> afterState,
      String reason) {
    auditLogWriter.write(
        AppendAuditLogCommand.forCurrentActorAction(
            environmentId,
            action,
            "system_config",
            resourceId,
            resourceId,
            beforeState,
            afterState,
            reason));
  }
}
