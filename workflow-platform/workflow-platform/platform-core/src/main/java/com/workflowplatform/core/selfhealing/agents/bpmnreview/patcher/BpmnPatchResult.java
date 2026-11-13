package com.workflowplatform.core.selfhealing.agents.bpmnreview.patcher;

import java.util.List;

public record BpmnPatchResult(
    boolean success,
    String newBpmnXml,
    List<String> appliedOperations,
    List<String> warnings,
    String error) {

  public BpmnPatchResult {
    appliedOperations = appliedOperations == null ? List.of() : List.copyOf(appliedOperations);
    warnings = warnings == null ? List.of() : List.copyOf(warnings);
  }

  public static BpmnPatchResult ok(String xml, List<String> applied, List<String> warnings) {
    return new BpmnPatchResult(true, xml, applied, warnings, null);
  }

  public static BpmnPatchResult fail(String error, List<String> warnings) {
    return new BpmnPatchResult(false, null, List.of(), warnings, error);
  }
}
