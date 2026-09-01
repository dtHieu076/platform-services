package com.workflowplatform.core.bpmnevent.wiring;

import com.workflowplatform.core.bpmnevent.interfaces.rest.mapper.BpmnEventRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BpmnEventRestConfig {
    @Bean
    BpmnEventRestMapper bpmnEventRestMapper() {
        return new BpmnEventRestMapper();
    }
}
