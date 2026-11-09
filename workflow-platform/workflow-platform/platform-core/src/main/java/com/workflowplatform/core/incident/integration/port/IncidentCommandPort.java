package com.workflowplatform.core.incident.integration.port;

import java.util.UUID;

public interface IncidentCommandPort {

    UUID enqueueBulkRetry(UUID environmentId, String note);

    void resolveIncident(Long zeebeIncidentKey);
}