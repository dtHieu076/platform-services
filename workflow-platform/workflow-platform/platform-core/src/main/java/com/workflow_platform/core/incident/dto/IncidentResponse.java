package com.workflow_platform.core.incident.dto;

import lombok.Value;
import java.time.ZonedDateTime;
import java.util.UUID;

@Value
public class IncidentResponse {
    UUID id;
    String camundaIncidentId;
    UUID processInstanceId;
    UUID externalTaskId;
    String incidentType;
    String incidentMessage;
    String status;
    int retryAttempts;
    ZonedDateTime createdAt;
}
