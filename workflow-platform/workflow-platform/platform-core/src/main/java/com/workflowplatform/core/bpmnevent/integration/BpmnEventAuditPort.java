package com.workflowplatform.core.bpmnevent.integration;

import java.util.Map;
import java.util.UUID;

public interface BpmnEventAuditPort {

  void record(
      UUID environmentId,
      String action,
      String resourceType,
      String resourceName,
      Map<String, Object> details);
}
