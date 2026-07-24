package com.workflowplatform.core.systemconfig.dto;

import lombok.*;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RestoreConfigRequest {
    private Map<String, Object> config;
    private Boolean dryRun;
    private String reason;
}
