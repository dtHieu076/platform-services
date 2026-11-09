package com.workflowplatform.core.integration.integration.port;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface ProcessDefinitionLookupPort {

  Optional<ProcessDefinitionSummary> findById(UUID processDefinitionId);

  Map<UUID, ProcessDefinitionSummary> findAllByIds(Collection<UUID> ids);

  record ProcessDefinitionSummary(
      UUID id, String bpmnProcessId, String name, int latestVersion, String status) {}
}
