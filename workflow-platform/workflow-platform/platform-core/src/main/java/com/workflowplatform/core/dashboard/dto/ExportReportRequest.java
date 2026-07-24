package com.workflowplatform.core.dashboard.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Request payload for exporting historical execution reports.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportReportRequest {
    private String scope; // instances | incidents | jobs
    private Instant from;
    private Instant to;
    private String format; // csv | excel
    private UUID processDefinitionId; // Added to resolve compiling issue
}