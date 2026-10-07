package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.processinstance.application.port.out.AuditLogPort;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class AuditLogAdapter implements AuditLogPort {

  private static final String RESOURCE_TYPE = "process_instance";

  private final AuditLogWriter auditLogWriter;

  public AuditLogAdapter(AuditLogWriter auditLogWriter) {
    this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
  }

  @Override
  public void record(
      UUID environmentId,
      String action,
      UUID resourceId,
      String reason,
      UUID actorId,
      Map<String, Object> afterState) {
    if (resourceId == null || action == null) {
      return;
    }
    auditLogWriter.write(
        AppendAuditLogCommand.forCurrentActorAction(
            environmentId,
            action,
            RESOURCE_TYPE,
            resourceId.toString(),
            null,
            null,
            afterState,
            reason));
  }
}
