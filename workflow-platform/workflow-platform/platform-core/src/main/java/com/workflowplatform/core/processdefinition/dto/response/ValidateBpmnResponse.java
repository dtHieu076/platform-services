package com.workflowplatform.core.processdefinition.dto.response;

import java.util.List;

public record ValidateBpmnResponse(
    boolean valid,
    String bpmnProcessId,
    List<String> errors,
    List<String> warnings,
    List<BpmnServiceTaskResponse> serviceTasks,
    List<BpmnMessageEventResponse> messageEvents) {

  public ValidateBpmnResponse {
    errors = errors == null ? List.of() : List.copyOf(errors);
    warnings = warnings == null ? List.of() : List.copyOf(warnings);
    serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
    messageEvents = messageEvents == null ? List.of() : List.copyOf(messageEvents);
  }

  // Backward-compat overload (existing callers)
  public static ValidateBpmnResponse success(
      String bpmnProcessId, List<String> warnings, List<BpmnServiceTaskResponse> serviceTasks) {
    return success(bpmnProcessId, warnings, serviceTasks, List.of());
  }

  public static ValidateBpmnResponse success(
      String bpmnProcessId,
      List<String> warnings,
      List<BpmnServiceTaskResponse> serviceTasks,
      List<BpmnMessageEventResponse> messageEvents) {
    return new ValidateBpmnResponse(
        true, bpmnProcessId, List.of(), warnings, serviceTasks, messageEvents);
  }

  public static ValidateBpmnResponse failure(
      String bpmnProcessId, List<String> errors, List<String> warnings) {
    return new ValidateBpmnResponse(false, bpmnProcessId, errors, warnings, List.of(), List.of());
  }

  public record BpmnServiceTaskResponse(String elementId, String elementName, String topicName) {}

  public record BpmnMessageEventResponse(
      String elementId,
      String elementName,
      String messageName,
      String correlationKeyExpr,
      String elementType) {}
}
