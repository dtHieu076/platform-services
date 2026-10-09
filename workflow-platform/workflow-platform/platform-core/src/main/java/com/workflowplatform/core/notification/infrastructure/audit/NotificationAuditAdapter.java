package com.workflowplatform.core.notification.infrastructure.audit;

import com.workflowplatform.core.notification.application.port.out.NotificationAuditPort;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class NotificationAuditAdapter implements NotificationAuditPort {
  @Override
  public void record(
      UUID environmentId,
      String action,
      String resourceType,
      String resourceId,
      Map<String, Object> details) {
    // Boundary adapter. Wire to auditlog in a hardening pass.
  }
}
