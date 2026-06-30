package com.workflow_platform.core.incident.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentCommentResponse {
    private UUID id;
    private UUID incidentId;
    private String comment;
    private UUID commentedBy;
    private String commentedByName;
    private ZonedDateTime createdAt;
}