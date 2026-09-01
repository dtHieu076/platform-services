package com.workflowplatform.core.bpmnevent.application.usecase;

import com.workflowplatform.core.bpmnevent.application.command.BroadcastSignalCommand;
import com.workflowplatform.core.bpmnevent.application.mapper.BroadcastSignalViewMapper;
import com.workflowplatform.core.bpmnevent.application.port.in.BroadcastSignalUseCase;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventAuditPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventEnvironmentPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventSecurityPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventTimePort;
import com.workflowplatform.core.bpmnevent.application.view.BroadcastSignalView;
import com.workflowplatform.core.bpmnevent.domain.model.BpmnSignalBroadcast;
import com.workflowplatform.core.bpmnevent.domain.policy.BpmnSignalBroadcastPolicy;
import com.workflowplatform.core.bpmnevent.domain.valueobject.BpmnEventVariables;
import com.workflowplatform.core.bpmnevent.domain.valueobject.SignalName;
import com.workflowplatform.core.shared.application.workflowengine.command.BroadcastWorkflowSignalCommand;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowMessagePort;
import java.util.Map;

public final class BroadcastSignalHandler implements BroadcastSignalUseCase {
    private final BpmnEventEnvironmentPort environments;
    private final BpmnEventSecurityPort security;
    private final WorkflowMessagePort workflowMessages;
    private final BpmnEventAuditPort audit;
    private final BpmnEventTimePort time;
    private final BpmnSignalBroadcastPolicy policy;
    private final BroadcastSignalViewMapper mapper;

    public BroadcastSignalHandler(
            BpmnEventEnvironmentPort environments,
            BpmnEventSecurityPort security,
            WorkflowMessagePort workflowMessages,
            BpmnEventAuditPort audit,
            BpmnEventTimePort time,
            BpmnSignalBroadcastPolicy policy,
            BroadcastSignalViewMapper mapper) {
        this.environments = environments;
        this.security = security;
        this.workflowMessages = workflowMessages;
        this.audit = audit;
        this.time = time;
        this.policy = policy;
        this.mapper = mapper;
    }

    @Override
    public BroadcastSignalView execute(BroadcastSignalCommand command) {
        security.requireAuthenticatedPrincipal();
        var environmentId = environments.resolve(command.environment());
        var broadcast = new BpmnSignalBroadcast(
                environmentId,
                SignalName.of(command.name()),
                BpmnEventVariables.of(command.variables()));
        policy.validate(broadcast);

        workflowMessages.broadcast(new BroadcastWorkflowSignalCommand(
                broadcast.name().value(),
                broadcast.variables().value()));

        audit.record(environmentId, "SIGNAL_BROADCASTED", "BPMN_SIGNAL", command.name(), Map.of());
        return mapper.toView(time.now());
    }
}
