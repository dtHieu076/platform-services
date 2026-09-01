package com.workflowplatform.core.platform.workflowengine.zeebe.export.wiring;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.queue.InMemoryZeebeExportQueueAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeebeExportQueueConfig {
    @Bean ZeebeExportQueuePort zeebeExportQueuePort() { return new InMemoryZeebeExportQueueAdapter(); }
}
