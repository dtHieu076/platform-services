package com.workflowplatform.core.inboundwebhook.integration.adapter;

import com.workflowplatform.core.inboundwebhook.integration.port.WebhookMessageTriggerPort;
import com.workflowplatform.core.shared.workflowengine.command.BroadcastWorkflowSignalCommand;
import com.workflowplatform.core.shared.workflowengine.command.PublishWorkflowMessageCommand;
import com.workflowplatform.core.shared.workflowengine.port.WorkflowMessagePort;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageTriggerAdapter implements WebhookMessageTriggerPort {

  private final WorkflowMessagePort workflowMessagePort;

  @Override
  public void correlateMessage(
      String messageName, String correlationKey, Map<String, Object> variables) {
    workflowMessagePort.publish(
        new PublishWorkflowMessageCommand(
            messageName,
            correlationKey,
            null, // messageId
            variables == null ? Map.of() : variables,
            null // TTL
            ));
  }

  @Override
  public void broadcastSignal(String signalName, Map<String, Object> variables) {
    workflowMessagePort.broadcast(
        new BroadcastWorkflowSignalCommand(signalName, variables == null ? Map.of() : variables));
  }
}
