package com.workflowplatform.core.selfhealing.domain.bpmn.vo;

import java.util.List;

public record BpmnSnapshot(
    String processId,
    String processName,
    List<ServiceTaskInfo> serviceTasks,
    List<GatewayInfo> gateways,
    List<MultiInstanceInfo> multiInstances,
    List<MessageEventInfo> messageEvents,
    List<BoundaryTimerInfo> boundaryTimers,
    List<SubprocessInfo> subprocesses,
    int maxSubprocessDepth) {

  public BpmnSnapshot {
    serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
    gateways = gateways == null ? List.of() : List.copyOf(gateways);
    multiInstances = multiInstances == null ? List.of() : List.copyOf(multiInstances);
    messageEvents = messageEvents == null ? List.of() : List.copyOf(messageEvents);
    boundaryTimers = boundaryTimers == null ? List.of() : List.copyOf(boundaryTimers);
    subprocesses = subprocesses == null ? List.of() : List.copyOf(subprocesses);
  }

  public record ServiceTaskInfo(
      String elementId, String elementName, String topicName, Integer retries) {}

  public record GatewayInfo(
      String elementId,
      String elementName,
      String gatewayType,
      boolean hasDefaultFlow,
      List<String> outgoingFlowIds) {

    public GatewayInfo {
      outgoingFlowIds = outgoingFlowIds == null ? List.of() : List.copyOf(outgoingFlowIds);
    }
  }

  public record MultiInstanceInfo(
      String parentElementId,
      String parentElementName,
      String parentType,
      boolean hasCompletionCondition) {}

  /**
   * messageElementId = id attribute của <bpmn:message> được tham chiếu bởi event. Khác với
   * elementId (id của catch/boundary event) — patch subscription phải target vào <bpmn:message>,
   * không phải event element.
   */
  public record MessageEventInfo(
      String elementId,
      String elementName,
      String messageName,
      String messageElementId,
      String correlationKeyExpr,
      String elementType) {}

  public record BoundaryTimerInfo(
      String elementId,
      String elementName,
      String attachedToRef,
      boolean cancelActivityExplicit,
      boolean interrupting) {}

  public record SubprocessInfo(String elementId, String elementName, int depth) {}
}
