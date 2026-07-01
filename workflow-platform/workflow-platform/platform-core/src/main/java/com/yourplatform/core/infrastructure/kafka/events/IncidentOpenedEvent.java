package com.yourplatform.core.infrastructure.kafka.events;

import java.util.UUID;

public class IncidentOpenedEvent extends DomainEvent {
    private final UUID incidentId;
    private final UUID processInstanceId;
    private final String incidentType;

    public IncidentOpenedEvent(UUID environmentId, UUID incidentId, UUID processInstanceId, String incidentType) {
        super("incident.opened", environmentId);
        this.incidentId = incidentId;
        this.processInstanceId = processInstanceId;
        this.incidentType = incidentType;
    }

    public UUID getIncidentId() { return incidentId; }
    public UUID getProcessInstanceId() { return processInstanceId; }
    public String getIncidentType() { return incidentType; }
}
