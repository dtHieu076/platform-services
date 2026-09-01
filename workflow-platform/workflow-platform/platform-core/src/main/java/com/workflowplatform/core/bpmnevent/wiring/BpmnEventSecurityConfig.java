package com.workflowplatform.core.bpmnevent.wiring;

import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventSecurityPort;
import com.workflowplatform.core.bpmnevent.infrastructure.security.BpmnEventSecurityAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BpmnEventSecurityConfig {
    @Bean
    BpmnEventSecurityPort bpmnEventSecurityPort() {
        return new BpmnEventSecurityAdapter();
    }
}
