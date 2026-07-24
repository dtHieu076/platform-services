package com.workflowplatform.core.systemconfig.dto;

import lombok.*;
import java.time.Instant;
import java.util.Map;

/**
 * Response payload representing exported system configuration properties.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportConfigResponse {
    private Map<String, Object> config;
    private Instant exportedAt;
}