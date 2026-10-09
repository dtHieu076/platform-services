package com.workflowplatform.core.bpmnevent.application.usecase;

import com.workflowplatform.core.bpmnevent.application.command.BroadcastSignalCommand;
import com.workflowplatform.core.bpmnevent.application.mapper.BroadcastSignalViewMapper;
import com.workflowplatform.core.bpmnevent.application.port.in.BroadcastSignalUseCase;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventAuditPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventEnvironmentPort;
import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventSecurityPort;
import com.workflowplatform.core.bpmnevent.application.view.BroadcastSignalView;
import com.workflowplatform.core.bpmnevent.domain.model.BpmnSignalBroadcast;
import com.workflowplatform.core.bpmnevent.domain.policy.BpmnSignalBroadcastPolicy;
import com.workflowplatform.core.bpmnevent.domain.valueobject.BpmnEventVariables;
import com.workflowplatform.core.bpmnevent.domain.valueobject.SignalName;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import com.workflowplatform.core.shared.application.workflowengine.command.BroadcastWorkflowSignalCommand;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowMessagePort;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class BroadcastSignalHandler implements BroadcastSignalUseCase {

  private final BpmnEventEnvironmentPort environments;
  private final BpmnEventSecurityPort security;
  private final WorkflowMessagePort workflowMessages;
  private final BpmnEventAuditPort audit;
  private final ClockPort time;
  private final BpmnSignalBroadcastPolicy policy;
  private final BroadcastSignalViewMapper mapper;

  @Override
  public BroadcastSignalView execute(BroadcastSignalCommand command) {
    security.requireAuthenticatedPrincipal();
    var environmentId = environments.resolve(command.environment());
    var broadcast =
        new BpmnSignalBroadcast(
            environmentId,
            SignalName.of(command.name()),
            BpmnEventVariables.of(command.variables()));
    policy.validate(broadcast);

    workflowMessages.broadcast(
        new BroadcastWorkflowSignalCommand(
            broadcast.name().value(), broadcast.variables().value()));

    audit.record(environmentId, "SIGNAL_BROADCASTED", "BPMN_SIGNAL", command.name(), Map.of());
    return mapper.toView(time.now());
  }
}
