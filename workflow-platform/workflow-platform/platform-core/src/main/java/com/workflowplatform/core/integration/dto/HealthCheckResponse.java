package com.workflowplatform.core.integration.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthCheckResponse {
    private UUID serviceId;
    private Instant checkedAt;
    private String connectionStatus; // online | offline
    private Integer lastHeartbeatSecondsAgo;
    private ProbeResult probeResult;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProbeResult {
        private String method; // heartbeat_check
        private Boolean success;
        private Integer latencyMs;
        private String detail;
    }
}
