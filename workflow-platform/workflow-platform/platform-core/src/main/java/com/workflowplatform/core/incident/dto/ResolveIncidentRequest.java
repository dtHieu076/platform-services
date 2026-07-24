package com.workflowplatform.core.incident.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResolveIncidentRequest {
    private String resolutionNote;
}
