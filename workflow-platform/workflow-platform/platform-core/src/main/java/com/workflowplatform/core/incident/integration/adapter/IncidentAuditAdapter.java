package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.IncidentAuditPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Adapter audit cho module incident.
 *
 * <p>Code cũ là no-op — giữ nguyên để không đổi behavior. TODO: wire với AuditLogWriter khi có yêu
 * cầu.
 */
@Component
public class IncidentAuditAdapter implements IncidentAuditPort {

  @Override
  public void record(String action, UUID incidentId, String reason, UUID actorId) {
    // no-op — giữ behavior cũ
  }
}
