package com.workflowplatform.core.bpmnevent.wiring;

import com.workflowplatform.core.bpmnevent.application.mapper.BroadcastSignalViewMapper;
import com.workflowplatform.core.bpmnevent.application.mapper.PublishMessageViewMapper;
import com.workflowplatform.core.bpmnevent.domain.policy.BpmnMessagePublishPolicy;
import com.workflowplatform.core.bpmnevent.domain.policy.BpmnSignalBroadcastPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BpmnEventUseCaseConfig {
    @Bean PublishMessageViewMapper publishMessageViewMapper() { return new PublishMessageViewMapper(); }
    @Bean BroadcastSignalViewMapper broadcastSignalViewMapper() { return new BroadcastSignalViewMapper(); }
    @Bean BpmnMessagePublishPolicy bpmnMessagePublishPolicy() { return new BpmnMessagePublishPolicy(); }
    @Bean BpmnSignalBroadcastPolicy bpmnSignalBroadcastPolicy() { return new BpmnSignalBroadcastPolicy(); }
}
