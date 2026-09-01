package com.workflowplatform.core.bpmnevent.application.usecase;

import com.workflowplatform.core.bpmnevent.application.command.PublishMessageCommand;
import com.workflowplatform.core.bpmnevent.application.mapper.PublishMessageViewMapper;
import com.workflowplatform.core.bpmnevent.application.port.in.PublishMessageUseCase;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventAuditPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventEnvironmentPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventSecurityPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventTimePort;
import com.workflowplatform.core.bpmnevent.application.view.PublishMessageView;
import com.workflowplatform.core.bpmnevent.domain.model.BpmnMessagePublication;
import com.workflowplatform.core.bpmnevent.domain.policy.BpmnMessagePublishPolicy;
import com.workflowplatform.core.bpmnevent.domain.valueobject.BpmnEventVariables;
import com.workflowplatform.core.bpmnevent.domain.valueobject.CorrelationKey;
import com.workflowplatform.core.bpmnevent.domain.valueobject.MessageId;
import com.workflowplatform.core.bpmnevent.domain.valueobject.MessageName;
import com.workflowplatform.core.bpmnevent.domain.valueobject.MessageTtl;
import com.workflowplatform.core.shared.application.workflowengine.command.PublishWorkflowMessageCommand;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowMessagePort;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PublishMessageHandler implements PublishMessageUseCase {
    private final BpmnEventEnvironmentPort environments;
    private final BpmnEventSecurityPort security;
    private final WorkflowMessagePort workflowMessages;
    private final BpmnEventAuditPort audit;
    private final BpmnEventTimePort time;
    private final BpmnMessagePublishPolicy policy;
    private final PublishMessageViewMapper mapper;

    public PublishMessageHandler(
            BpmnEventEnvironmentPort environments,
            BpmnEventSecurityPort security,
            WorkflowMessagePort workflowMessages,
            BpmnEventAuditPort audit,
            BpmnEventTimePort time,
            BpmnMessagePublishPolicy policy,
            PublishMessageViewMapper mapper) {
        this.environments = environments;
        this.security = security;
        this.workflowMessages = workflowMessages;
        this.audit = audit;
        this.time = time;
        this.policy = policy;
        this.mapper = mapper;
    }

    @Override
    public PublishMessageView execute(PublishMessageCommand command) {
        security.requireAuthenticatedPrincipal();
        var environmentId = environments.resolve(command.environment());
        var publication = new BpmnMessagePublication(
                environmentId,
                MessageName.of(command.name()),
                CorrelationKey.of(command.correlationKey()),
                MessageId.of(command.messageId()),
                MessageTtl.of(command.timeToLive()),
                BpmnEventVariables.of(command.variables()));
        policy.validate(publication);

        var result = workflowMessages.publish(new PublishWorkflowMessageCommand(
                publication.name().value(),
                publication.correlationKey().value(),
                publication.messageId().value(),
                publication.variables().value(),
                publication.ttl().value()));

        Map<String, Object> details = new LinkedHashMap<>();
        if (result.messageId() != null) {
            details.put("messageId", result.messageId());
        }
        audit.record(environmentId, "MESSAGE_PUBLISHED", "BPMN_MESSAGE", command.name(), details);
        return mapper.toView(result.messageId(), time.now());
    }
}
