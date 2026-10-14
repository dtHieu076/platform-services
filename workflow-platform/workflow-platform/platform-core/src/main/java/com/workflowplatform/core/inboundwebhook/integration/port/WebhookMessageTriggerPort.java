package com.workflowplatform.core.inboundwebhook.integration.port;

import java.util.Map;

public interface WebhookMessageTriggerPort {

  void correlateMessage(String messageName, String correlationKey, Map<String, Object> variables);

  void broadcastSignal(String signalName, Map<String, Object> variables);
}
