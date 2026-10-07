package com.workflowplatform.core.processinstance.infrastructure.zeebe;

import com.workflowplatform.core.processinstance.application.port.out.ZeebeProcessInstanceCommandPort;
import com.workflowplatform.core.shared.application.workflowengine.command.StartWorkflowCommand;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowInstanceCommandPort;
import java.util.Map;
import java.util.Objects;

public final class ZeebeProcessInstanceCommandAdapter implements ZeebeProcessInstanceCommandPort {

  private final WorkflowInstanceCommandPort workflowInstanceCommandPort;

  public ZeebeProcessInstanceCommandAdapter(
      WorkflowInstanceCommandPort workflowInstanceCommandPort) {
    this.workflowInstanceCommandPort =
        Objects.requireNonNull(workflowInstanceCommandPort, "workflowInstanceCommandPort");
  }

  @Override
  public StartResult start(String processKey, Map<String, Object> variables, String businessKey) {
    var result =
        workflowInstanceCommandPort.start(
            new StartWorkflowCommand(
                processKey,
                null, // version: null → Zeebe chọn latest (UC-PI-01 A4)
                businessKey,
                variables));

    return new StartResult(Long.parseLong(result.instance().value()));
  }

  @Override
  public void cancel(Long zeebeProcessInstanceKey) {
    // giữ nguyên hành vi hiện tại
  }

  @Override
  public void setVariable(
      Long zeebeProcessInstanceKey,
      String variableName,
      Object value,
      Long scopeElementInstanceKey) {
    // giữ nguyên hành vi hiện tại
  }
}
