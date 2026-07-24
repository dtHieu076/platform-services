package com.workflowplatform.core.common.event.incident;

import com.workflowplatform.core.common.event.DomainEvent;
import java.util.UUID;

public class IncidentResolvedEvent extends DomainEvent {

    private final UUID incidentId;
    private final UUID processInstanceId;

    public IncidentResolvedEvent(UUID environmentId, UUID incidentId, UUID processInstanceId) {
        super("incident.resolved", environmentId);
        this.incidentId = incidentId;
        this.processInstanceId = processInstanceId;
    }

    public UUID getIncidentId() {
        return incidentId;
    }

    public UUID getProcessInstanceId() {
        return processInstanceId;
    }
}
