package com.workflowplatform.core.processinstance.integration.adapter;

import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessDefinitionBpmnAdapter {

  private final ProcessDefinitionVersionRepository versions;

  public String getBpmnXml(UUID processDefinitionId, int version) {
    if (processDefinitionId == null || version <= 0) {
      return "";
    }
    return versions
        .findByProcessDefinitionIdAndVersionNumber(processDefinitionId, version)
        .map(v -> v.getBpmnContent())
        .orElse("");
  }
}
