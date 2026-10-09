package com.workflowplatform.core.processinstance.application.port.out;

import java.util.UUID;

public interface ProcessDefinitionBpmnPort {
  String getBpmnXml(UUID processDefinitionId, int version);
}
