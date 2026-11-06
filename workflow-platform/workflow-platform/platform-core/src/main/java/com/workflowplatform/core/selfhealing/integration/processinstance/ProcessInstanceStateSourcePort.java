package com.workflowplatform.core.selfhealing.integration.processinstance;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface ProcessInstanceStateSourcePort {

  Optional<InstanceSnapshot> getInstance(UUID instanceId);

  List<ActiveElementSnapshot> getActiveElements(UUID instanceId);

  Map<String, Object> getVariablesAt(UUID instanceId, Instant at);

  record InstanceSnapshot(
      UUID id,
      UUID processDefinitionId,
      Integer processDefinitionVersion,
      String status,
      Instant startTime,
      Instant endTime) {}

  record ActiveElementSnapshot(
      Long elementInstanceKey,
      String elementId,
      String elementType,
      String state,
      Instant activatedAt) {}
}
