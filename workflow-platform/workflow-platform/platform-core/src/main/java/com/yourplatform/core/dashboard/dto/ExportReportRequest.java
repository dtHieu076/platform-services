package com.yourplatform.core.dashboard.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportReportRequest {
    private List<String> scope; // instances | incidents | jobs
    private OffsetDateTime from;
    private OffsetDateTime to;
    private String format; // csv | excel
}
