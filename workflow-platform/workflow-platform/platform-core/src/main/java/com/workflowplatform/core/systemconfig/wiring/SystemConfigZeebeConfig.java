package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.systemconfig.application.port.out.ZeebeTopologyPort;
import com.workflowplatform.core.systemconfig.infrastructure.zeebe.ZeebeTopologyAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigZeebeConfig {
    @Bean ZeebeTopologyPort zeebeTopologyPort() { return new ZeebeTopologyAdapter(); }
}
