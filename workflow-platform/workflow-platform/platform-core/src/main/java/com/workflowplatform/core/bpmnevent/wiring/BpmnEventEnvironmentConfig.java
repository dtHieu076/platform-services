package com.workflowplatform.core.bpmnevent.wiring;

import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventEnvironmentPort;
import com.workflowplatform.core.bpmnevent.infrastructure.environment.BpmnEventEnvironmentAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BpmnEventEnvironmentConfig {
    @Bean
    BpmnEventEnvironmentPort bpmnEventEnvironmentPort() {
        return new BpmnEventEnvironmentAdapter();
    }
}
