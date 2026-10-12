package com.workflowplatform.core.processdefinition.dto.response;

import java.util.List;

public record ValidateBpmnResponse(
    boolean valid,
    String bpmnProcessId,
    List<String> errors,
    List<String> warnings,
    List<BpmnServiceTaskResponse> serviceTasks) {

  public ValidateBpmnResponse {
    errors = errors == null ? List.of() : List.copyOf(errors);
    warnings = warnings == null ? List.of() : List.copyOf(warnings);
    serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
  }

  public static ValidateBpmnResponse success(
      String bpmnProcessId, List<String> warnings, List<BpmnServiceTaskResponse> serviceTasks) {
    return new ValidateBpmnResponse(true, bpmnProcessId, List.of(), warnings, serviceTasks);
  }

  public static ValidateBpmnResponse failure(
      String bpmnProcessId, List<String> errors, List<String> warnings) {
    return new ValidateBpmnResponse(false, bpmnProcessId, errors, warnings, List.of());
  }

  public record BpmnServiceTaskResponse(String elementId, String elementName, String topicName) {}
}
