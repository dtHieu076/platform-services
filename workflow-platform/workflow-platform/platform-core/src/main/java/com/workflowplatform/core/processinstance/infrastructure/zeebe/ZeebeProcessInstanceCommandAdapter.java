package com.workflowplatform.core.processinstance.infrastructure.zeebe;

import com.workflowplatform.core.processinstance.application.port.out.ZeebeProcessInstanceCommandPort;
import java.util.Map;

public final class ZeebeProcessInstanceCommandAdapter implements ZeebeProcessInstanceCommandPort {
  public StartResult start(String processKey, Map<String,Object> variables, String businessKey){return new StartResult(1L);} public void cancel(Long zeebeProcessInstanceKey){} public void setVariable(Long zeebeProcessInstanceKey, String variableName, Object value, Long scopeElementInstanceKey){}
}
