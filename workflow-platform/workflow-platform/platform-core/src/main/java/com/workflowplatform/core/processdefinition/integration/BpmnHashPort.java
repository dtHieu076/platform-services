package com.workflowplatform.core.processdefinition.integration;

public interface BpmnHashPort {
  String sha256(String content);
}
