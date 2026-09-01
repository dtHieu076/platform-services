package com.workflowplatform.core.bpmnevent.wiring;

import com.workflowplatform.core.bpmnevent.application.mapper.BroadcastSignalViewMapper;
import com.workflowplatform.core.bpmnevent.application.mapper.PublishMessageViewMapper;
import com.workflowplatform.core.bpmnevent.application.port.in.BroadcastSignalUseCase;
import com.workflowplatform.core.bpmnevent.application.port.in.PublishMessageUseCase;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventAuditPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventEnvironmentPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventSecurityPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventTimePort;
import com.workflowplatform.core.bpmnevent.application.usecase.BroadcastSignalHandler;
import com.workflowplatform.core.bpmnevent.application.usecase.PublishMessageHandler;
import com.workflowplatform.core.bpmnevent.domain.policy.BpmnMessagePublishPolicy;
import com.workflowplatform.core.bpmnevent.domain.policy.BpmnSignalBroadcastPolicy;
import com.workflowplatform.core.bpmnevent.infrastructure.transaction.TransactionalBroadcastSignalUseCase;
import com.workflowplatform.core.bpmnevent.infrastructure.transaction.TransactionalPublishMessageUseCase;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowMessagePort;
import java.time.Instant;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BpmnEventTransactionConfig {
    @Bean
    BpmnEventTimePort bpmnEventTimePort() {
        return Instant::now;
    }

    @Bean
    PublishMessageUseCase publishMessageUseCase(
            BpmnEventEnvironmentPort environments,
            BpmnEventSecurityPort security,
            WorkflowMessagePort workflowMessages,
            BpmnEventAuditPort audit,
            BpmnEventTimePort time,
            BpmnMessagePublishPolicy policy,
            PublishMessageViewMapper mapper) {
        return new TransactionalPublishMessageUseCase(new PublishMessageHandler(
                environments, security, workflowMessages, audit, time, policy, mapper));
    }

    @Bean
    BroadcastSignalUseCase broadcastSignalUseCase(
            BpmnEventEnvironmentPort environments,
            BpmnEventSecurityPort security,
            WorkflowMessagePort workflowMessages,
            BpmnEventAuditPort audit,
            BpmnEventTimePort time,
            BpmnSignalBroadcastPolicy policy,
            BroadcastSignalViewMapper mapper) {
        return new TransactionalBroadcastSignalUseCase(new BroadcastSignalHandler(
                environments, security, workflowMessages, audit, time, policy, mapper));
    }
}
