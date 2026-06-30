package com.workflow_platform.core.systemconfig.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportConfigsResponse {
    private String exportFormat;
    private ZonedDateTime exportedAt;
    private Map<String, Object> config;
}