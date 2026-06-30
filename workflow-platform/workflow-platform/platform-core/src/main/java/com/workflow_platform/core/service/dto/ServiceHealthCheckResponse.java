package com.workflow_platform.core.service.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceHealthCheckResponse {
    private UUID serviceId;
    private ZonedDateTime checkedAt;
    private String connectionStatus;
    private Long lastHeartbeatSecondsAgo;
    private ProbeResult probeResult;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProbeResult {
        private String method;
        private boolean success;
        private Long latencyMs;
        private String detail;
    }
}