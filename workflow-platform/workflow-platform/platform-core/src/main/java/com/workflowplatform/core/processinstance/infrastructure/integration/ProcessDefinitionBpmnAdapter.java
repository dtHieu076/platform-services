package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionVersionRepositoryPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessDefinitionBpmnPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessDefinitionBpmnAdapter implements ProcessDefinitionBpmnPort {

  private final ProcessDefinitionVersionRepositoryPort versions;

  @Override
  public String getBpmnXml(UUID processDefinitionId, int version) {
    if (processDefinitionId == null || version <= 0) {
      return "";
    }
    return versions
        .findByDefinitionIdAndVersion(processDefinitionId, version)
        .map(v -> v.bpmnContent().value())
        .orElse("");
  }
}
