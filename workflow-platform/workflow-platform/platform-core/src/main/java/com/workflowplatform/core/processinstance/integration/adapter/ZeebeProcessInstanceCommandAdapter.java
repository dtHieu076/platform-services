package com.workflowplatform.core.processinstance.integration.adapter;

import com.workflowplatform.core.processinstance.integration.port.ZeebeProcessInstanceCommandPort;
import com.workflowplatform.core.processinstance.integration.port.ZeebeProcessInstanceCommandPort.StartResult;
import com.workflowplatform.core.shared.workflowengine.command.StartWorkflowCommand;
import com.workflowplatform.core.shared.workflowengine.port.WorkflowInstanceCommandPort;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ZeebeProcessInstanceCommandAdapter implements ZeebeProcessInstanceCommandPort {

  private final WorkflowInstanceCommandPort workflowInstanceCommandPort;

  @Override
  public StartResult start(String processKey, Map<String, Object> variables, String businessKey) {
    var result =
        workflowInstanceCommandPort.start(
            new StartWorkflowCommand(
                processKey,
                null, // version null → Zeebe chọn latest
                businessKey,
                variables));

    return new StartResult(Long.parseLong(result.instance().value()));
  }

  @Override
  public void cancel(Long zeebeProcessInstanceKey) {
    // Code cũ giữ nguyên — chưa implement cancel thật
  }

  @Override
  public void setVariable(
      Long zeebeProcessInstanceKey,
      String variableName,
      Object value,
      Long scopeElementInstanceKey) {
    // Code cũ giữ nguyên — chưa implement setVariable thật
  }
}
