package com.workflowplatform.core.infrastructure.zeebe;

import com.workflowplatform.core.infrastructure.zeebe.dto.TopologyResult;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Tích hợp trạng thái kết nối Zeebe Gateway vào Spring Boot Actuator
 * (/actuator/health).
 */
@Component
@RequiredArgsConstructor
public class ZeebeTopologyHealthIndicator implements HealthIndicator {

    private final ZeebeCommandService zeebeCommandService;

    @Override
    public Health health() {
        TopologyResult result = zeebeCommandService.checkTopology();
        if (result.success()) {
            return Health.up()
                    .withDetail("latencyMs", result.latencyMs())
                    .withDetail("message", "Connected to Zeebe Gateway")
                    .build();
        } else {
            return Health.down()
                    .withDetail("latencyMs", result.latencyMs())
                    .withDetail("error", result.error())
                    .build();
        }
    }
}