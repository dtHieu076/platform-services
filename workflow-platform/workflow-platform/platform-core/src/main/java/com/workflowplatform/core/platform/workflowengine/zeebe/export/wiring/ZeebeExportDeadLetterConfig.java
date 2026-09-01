package com.workflowplatform.core.platform.workflowengine.zeebe.export.wiring;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.deadletter.LogZeebeExportDeadLetterAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeebeExportDeadLetterConfig {
    @Bean ZeebeExportDeadLetterPort zeebeExportDeadLetterPort() { return new LogZeebeExportDeadLetterAdapter(); }
}
