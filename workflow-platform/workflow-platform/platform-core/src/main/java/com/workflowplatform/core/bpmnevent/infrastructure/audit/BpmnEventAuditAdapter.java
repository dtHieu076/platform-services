package com.workflowplatform.core.bpmnevent.infrastructure.audit;

import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventAuditPort;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class BpmnEventAuditAdapter implements BpmnEventAuditPort {
  @Override
  public void record(
      UUID environmentId,
      String action,
      String resourceType,
      String resourceName,
      Map<String, Object> details) {
    // Boundary adapter. Wire to auditlog AuditLogWriter in a later hardening pass when the stable
    // audit contract is confirmed.
  }
}
