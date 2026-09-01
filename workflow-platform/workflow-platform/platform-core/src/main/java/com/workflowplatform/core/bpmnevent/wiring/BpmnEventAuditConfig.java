package com.workflowplatform.core.bpmnevent.wiring;

import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventAuditPort;
import com.workflowplatform.core.bpmnevent.infrastructure.audit.BpmnEventAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BpmnEventAuditConfig {
    @Bean
    BpmnEventAuditPort bpmnEventAuditPort() {
        return new BpmnEventAuditAdapter();
    }
}
