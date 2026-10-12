package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.ProcessDefinitionLookupPort;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessDefinitionLookupAdapter implements ProcessDefinitionLookupPort {

  private final ProcessDefinitionRepository repository;

  @Override
  public String processName(UUID processDefinitionId) {
    if (processDefinitionId == null) {
      return null;
    }
    return repository.findById(processDefinitionId).map(entity -> entity.getName()).orElse(null);
  }
}
