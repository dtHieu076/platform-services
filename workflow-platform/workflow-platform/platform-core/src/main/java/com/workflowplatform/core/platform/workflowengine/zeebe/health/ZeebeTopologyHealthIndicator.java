package com.workflowplatform.core.platform.workflowengine.zeebe.health;

import io.camunda.zeebe.client.ZeebeClient;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

public class ZeebeTopologyHealthIndicator implements HealthIndicator {
    private final ZeebeClient zeebeClient;

    public ZeebeTopologyHealthIndicator(ZeebeClient zeebeClient) {
        this.zeebeClient = zeebeClient;
    }

    @Override
    public Health health() {
        try {
            var topology = zeebeClient.newTopologyRequest().send().join();
            return Health.up().withDetail("brokers", topology.getBrokers().size()).build();
        } catch (RuntimeException ex) {
            return Health.down(ex).build();
        }
    }
}
