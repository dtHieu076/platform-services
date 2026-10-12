package com.workflowplatform.core.processdefinition.integration;

import com.workflowplatform.core.processdefinition.dto.response.VersionDiffResponse;

public interface BpmnDiffPort {
  VersionDiffResponse diff(
      int fromVersion, String fromBpmnContent, int toVersion, String toBpmnContent);
}
