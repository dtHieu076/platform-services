package com.yourplatform.core.systemconfig.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime exportedAt;
}