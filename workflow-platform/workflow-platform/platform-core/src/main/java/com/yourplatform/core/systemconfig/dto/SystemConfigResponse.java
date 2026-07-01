package com.yourplatform.core.systemconfig.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime updatedAt;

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
