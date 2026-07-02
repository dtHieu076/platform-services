package com.yourplatform.core.incident.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime lastRetryAt;
    private OffsetDateTime resolvedAt;
    private String resolvedByName;
    private String resolutionNote;
    private OffsetDateTime createdAt;
}
