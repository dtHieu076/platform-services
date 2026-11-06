package com.workflowplatform.core.selfhealing.integration.processinstance;

import com.workflowplatform.core.processinstance.entity.ProcessInstanceVariableEntity;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceElementRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceVariableRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaProcessInstanceStateSourceAdapter implements ProcessInstanceStateSourcePort {

  private final ProcessInstanceRepository instances;
  private final ProcessInstanceElementRepository elements;
  private final ProcessInstanceVariableRepository variables;

  @Override
  public Optional<InstanceSnapshot> getInstance(UUID instanceId) {
    if (instanceId == null) return Optional.empty();
    return instances
        .findById(instanceId)
        .map(
            e ->
                new InstanceSnapshot(
                    e.getId(),
                    e.getProcessDefinitionId(),
                    e.getProcessVersion(),
                    e.getStatus(),
                    e.getStartTime(),
                    e.getEndTime()));
  }

  @Override
  public List<ActiveElementSnapshot> getActiveElements(UUID instanceId) {
    if (instanceId == null) return List.of();
    return elements.findActiveByProcessInstanceId(instanceId).stream()
        .map(
            e ->
                new ActiveElementSnapshot(
                    e.getElementInstanceKey(),
                    e.getElementId(),
                    e.getElementType(),
                    e.getState(),
                    e.getActivatedAt()))
        .toList();
  }

  @Override
  public Map<String, Object> getVariablesAt(UUID instanceId, Instant at) {
    if (instanceId == null) return Map.of();
    Map<String, Object> result = new LinkedHashMap<>();
    for (ProcessInstanceVariableEntity v : variables.findByProcessInstanceId(instanceId)) {
      if (at == null || v.getUpdatedAt() == null || !v.getUpdatedAt().isAfter(at)) {
        result.put(v.getVariableName(), v.getValue());
      }
    }
    return Map.copyOf(result);
  }
}
