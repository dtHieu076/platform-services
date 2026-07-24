package com.workflowplatform.core.incident.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentListItemResponse {
    private UUID id;
    private Long zeebeIncidentKey;
    private UUID processInstanceId;
    private String processKey;
    private String processName;
    private String topicName;
    private String elementName;
    private String incidentType;
    private String incidentMessage;
    private String status;
    private Integer retryAttempts;
    private Instant lastRetryAt;
    private Instant resolvedAt;
    private String resolvedByName;
    private String resolutionNote;
    private Instant createdAt;
}
