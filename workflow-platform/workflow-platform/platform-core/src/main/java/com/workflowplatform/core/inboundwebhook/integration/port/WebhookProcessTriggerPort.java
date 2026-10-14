package com.workflowplatform.core.inboundwebhook.integration.port;

import java.util.Map;

public interface WebhookProcessTriggerPort {

  /** Start process instance. Trả về Zeebe instance key nếu thành công. */
  TriggerResult startProcess(String processKey, Map<String, Object> variables);

  record TriggerResult(Long zeebeProcessInstanceKey) {}
}
