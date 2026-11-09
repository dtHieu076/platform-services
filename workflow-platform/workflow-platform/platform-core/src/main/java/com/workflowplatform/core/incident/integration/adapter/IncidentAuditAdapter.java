package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.port.IncidentAuditPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class IncidentAuditAdapter implements IncidentAuditPort {

    @Override
    public void record(String action, UUID incidentId, String reason, UUID actorId) {
        // no-op — giữ behavior cũ
    }
}