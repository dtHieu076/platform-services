package com.workflowplatform.core.systemconfig.dto;

import lombok.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemConfigResponse {
    private List<String> updatedKeys;
    private ConnectionTestResult connectionTestResult;
    private UUID updatedBy;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConnectionTestResult {
        private Boolean tested;
        private Boolean success;
        private Integer latencyMs;
        private String error;
    }
}
