package com.workflowplatform.core.processinstance.application.port.out;

import java.util.Map;
import java.util.UUID;

public interface AuditLogPort {
  void record(
      UUID environmentId,
      String action,
      UUID resourceId,
      String reason,
      UUID actorId,
      Map<String, Object> afterState);
}
