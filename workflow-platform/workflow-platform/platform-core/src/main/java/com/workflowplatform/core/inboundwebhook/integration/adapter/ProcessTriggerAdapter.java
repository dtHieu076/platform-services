package com.workflowplatform.core.inboundwebhook.integration.adapter;

import com.workflowplatform.core.inboundwebhook.integration.port.WebhookProcessTriggerPort;
import com.workflowplatform.core.shared.workflowengine.command.StartWorkflowCommand;
import com.workflowplatform.core.shared.workflowengine.port.WorkflowInstanceCommandPort;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessTriggerAdapter implements WebhookProcessTriggerPort {

  private final WorkflowInstanceCommandPort workflowInstanceCommandPort;

  @Override
  public TriggerResult startProcess(String processKey, Map<String, Object> variables) {
    var result =
        workflowInstanceCommandPort.start(
            new StartWorkflowCommand(
                processKey,
                null, // latest version
                null, // businessKey — đã có thể nằm trong variables
                variables == null ? Map.of() : variables));

    long key = Long.parseLong(result.instance().value());
    return new TriggerResult(key);
  }
}
