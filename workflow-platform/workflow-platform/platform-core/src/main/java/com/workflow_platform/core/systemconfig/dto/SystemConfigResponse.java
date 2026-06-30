package com.workflow_platform.core.systemconfig.dto;

import lombok.*;
import java.time.ZonedDateTime;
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
    private ZonedDateTime updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConnectionTestResult {
        private boolean tested;
        private boolean success;
        private Long latencyMs;
        private String error;
    }
}
