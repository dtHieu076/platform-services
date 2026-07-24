package com.workflowplatform.core.processinstance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessInstanceSummaryResponse {
    private UUID id;
    private String status; // running | suspended | completed | terminated | incident
    private int activeElementsCount;
    private int openIncidentsCount;
    private Instant endTime;
}