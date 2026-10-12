package com.workflowplatform.core.processinstance.integration.port;

import java.util.Map;

/**
 * Port wrap Zeebe SDK cho start/cancel/setVariable. Cô lập SDK để có thể đổi workflow engine hoặc
 * mock khi test.
 */
public interface ZeebeProcessInstanceCommandPort {

  StartResult start(String processKey, Map<String, Object> variables, String businessKey);

  void cancel(Long zeebeProcessInstanceKey);

  void setVariable(
      Long zeebeProcessInstanceKey,
      String variableName,
      Object value,
      Long scopeElementInstanceKey);

  record StartResult(Long zeebeProcessInstanceKey) {}
}
