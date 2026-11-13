package com.workflowplatform.core.processdefinition.integration;

import java.util.List;

public interface BpmnQualityCheckPort {

  /**
   * Chạy rule engine trên BPMN, trả về warnings có severity >= minSeverity. Không bao giờ throw —
   * fail thì trả về list rỗng (soft gate).
   */
  List<QualityWarning> check(String bpmnContent, String minSeverity);

  record QualityWarning(
      String ruleId, String severity, String elementId, String elementName, String title) {}
}
