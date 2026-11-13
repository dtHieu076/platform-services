package com.workflowplatform.core.processdefinition.dto.response;

import com.workflowplatform.core.processdefinition.integration.BpmnQualityCheckPort;
import java.util.List;
import java.util.UUID;

public record ValidateBpmnResponse(
    boolean valid,
    boolean canDeploy,
    String bpmnProcessId,
    List<String> errors,
    List<String> warnings,
    List<BpmnServiceTaskResponse> serviceTasks,
    List<BpmnMessageEventResponse> messageEvents,
    List<BpmnQualityCheckPort.QualityWarning> designWarnings,
    UUID agentReviewId) {

  public ValidateBpmnResponse {
    errors = errors == null ? List.of() : List.copyOf(errors);
    warnings = warnings == null ? List.of() : List.copyOf(warnings);
    serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
    messageEvents = messageEvents == null ? List.of() : List.copyOf(messageEvents);
    designWarnings = designWarnings == null ? List.of() : List.copyOf(designWarnings);
  }

  public ValidateBpmnResponse withAgentReviewId(UUID id) {
    return new ValidateBpmnResponse(
        valid,
        canDeploy,
        bpmnProcessId,
        errors,
        warnings,
        serviceTasks,
        messageEvents,
        designWarnings,
        id);
  }

  public ValidateBpmnResponse withDesignWarnings(List<BpmnQualityCheckPort.QualityWarning> dw) {
    return new ValidateBpmnResponse(
        valid,
        canDeploy,
        bpmnProcessId,
        errors,
        warnings,
        serviceTasks,
        messageEvents,
        dw,
        agentReviewId);
  }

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
        true,
        false,
        bpmnProcessId,
        List.of(),
        warnings,
        serviceTasks,
        messageEvents,
        List.of(),
        null);
  }

  public static ValidateBpmnResponse failure(
      String bpmnProcessId, List<String> errors, List<String> warnings) {
    return new ValidateBpmnResponse(
        false, false, bpmnProcessId, errors, warnings, List.of(), List.of(), List.of(), null);
  }

  public record BpmnServiceTaskResponse(String elementId, String elementName, String topicName) {}

  public record BpmnMessageEventResponse(
      String elementId,
      String elementName,
      String messageName,
      String correlationKeyExpr,
      String elementType) {}
}
