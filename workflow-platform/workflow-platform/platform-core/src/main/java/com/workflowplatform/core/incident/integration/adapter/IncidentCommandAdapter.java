package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.port.IncidentCommandPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class IncidentCommandAdapter implements IncidentCommandPort {

    @Override
    public UUID enqueueBulkRetry(UUID environmentId, String note) {
        // Placeholder — giữ behavior cũ
        return UUID.randomUUID();
    }

    @Override
    public void resolveIncident(Long zeebeIncidentKey) {
        // no-op — giữ behavior cũ
    }
}