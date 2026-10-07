package com.workflowplatform.core.processinstance.application.port.out;

import java.util.*;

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
