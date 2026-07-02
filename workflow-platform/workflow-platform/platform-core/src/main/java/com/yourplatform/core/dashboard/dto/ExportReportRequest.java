package com.yourplatform.core.dashboard.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime from;
    private OffsetDateTime to;
    private String format; // csv | excel
    private UUID processDefinitionId; // Added to resolve compiling issue
}