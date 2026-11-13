package com.workflowplatform.core.selfhealing.agents.bpmnreview.rules;

import com.workflowplatform.core.selfhealing.domain.bpmn.enums.AntiPatternSeverity;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.AntiPatternDetection;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.AntiPatternSpec;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnPatchOperation;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

public final class BpmnAntiPatternRules {

  private BpmnAntiPatternRules() {}

  @Component
  static class MessageEventCorrelationRule implements BpmnAntiPatternRule {
    private static final AntiPatternSpec SPEC =
        new AntiPatternSpec(
            "MESSAGE_EVENT_NO_CORRELATION",
            "Message event thiếu correlation key",
            "Message catch/boundary event tham chiếu <bpmn:message> không có "
                + "zeebe:subscription@correlationKey. Zeebe từ chối deploy hoặc message "
                + "không bao giờ correlate được với instance.",
            AntiPatternSeverity.CRITICAL);

    @Override
    public AntiPatternSpec spec() {
      return SPEC;
    }

    @Override
    public List<AntiPatternDetection> detect(BpmnSnapshot snapshot) {
      return snapshot.messageEvents().stream()
          .filter(e -> !"startEvent".equals(e.elementType()))
          .filter(e -> e.correlationKeyExpr() == null || e.correlationKeyExpr().isBlank())
          .map(e ->
              new AntiPatternDetection(
                  SPEC,
                  e.elementId(),
                  e.elementName(),
                  "Message '"
                      + safe(e.messageName())
                      + "' thiếu zeebe:subscription "
                      + "correlationKey",
                  "<bpmn:message id=\""
                      + safe(e.messageName())
                      + "\">\n"
                      + "  <bpmn:extensionElements>\n"
                      + "    <zeebe:subscription correlationKey=\"=businessKey\" />\n"
                      + "  </bpmn:extensionElements>\n"
                      + "</bpmn:message>"))
          .toList();
    }

    @Override
    public List<BpmnPatchOperation> patch(BpmnSnapshot snapshot, AntiPatternDetection detection) {
      var event =
          snapshot.messageEvents().stream()
              .filter(e -> e.elementId().equals(detection.elementId()))
              .findFirst()
              .orElse(null);
      if (event == null || event.messageElementId() == null) {
        return List.of();
      }
      return List.of(
          BpmnPatchOperation.insertChildWrapped(
              event.messageElementId(),
              List.of(
                  new BpmnPatchOperation.WrapperSpec(
                      "http://www.omg.org/spec/BPMN/20100524/MODEL", "extensionElements")),
              "http://camunda.org/schema/zeebe/1.0",
              "subscription",
              Map.of("correlationKey", "=businessKey"),
              null));
    }
  }

  @Component
  static class GatewayDefaultFlowRule implements BpmnAntiPatternRule {
    private static final AntiPatternSpec SPEC =
        new AntiPatternSpec(
            "GATEWAY_NO_DEFAULT_FLOW",
            "Gateway không khai báo default flow",
            "Exclusive/inclusive gateway không có attribute 'default'. Khi mọi điều kiện "
                + "đều false, token sẽ treo vĩnh viễn ở gateway.",
            AntiPatternSeverity.MEDIUM);

    @Override
    public AntiPatternSpec spec() {
      return SPEC;
    }

    @Override
    public List<AntiPatternDetection> detect(BpmnSnapshot snapshot) {
      return snapshot.gateways().stream()
          .filter(g -> "exclusive".equals(g.gatewayType()) || "inclusive".equals(g.gatewayType()))
          .filter(g -> !g.hasDefaultFlow())
          .map(g ->
              new AntiPatternDetection(
                  SPEC,
                  g.elementId(),
                  g.elementName(),
                  "Gateway '" + g.gatewayType() + "' không có attribute 'default'",
                  "Thêm attribute default=\"flow_default\" vào gateway '"
                      + g.elementId()
                      + "' "
                      + "và tạo <bpmn:sequenceFlow id=\"flow_default\" "
                      + "sourceRef=\""
                      + g.elementId()
                      + "\" targetRef=\"escalate_end\" />"))
          .toList();
    }

    @Override
    public List<BpmnPatchOperation> patch(BpmnSnapshot snapshot, AntiPatternDetection detection) {
      var gateway =
          snapshot.gateways().stream()
              .filter(g -> g.elementId().equals(detection.elementId()))
              .findFirst()
              .orElse(null);
      if (gateway == null || gateway.outgoingFlowIds().isEmpty()) {
        return List.of();
      }

      // Chiến lược: chọn outgoing flow CUỐI làm default.
      // → với GW_AmountV2 (outgoing = [F_H, F_L]) sẽ chọn F_L (low → End_Ok).
      String defaultFlowId = gateway.outgoingFlowIds().get(gateway.outgoingFlowIds().size() - 1);

      return List.of(
          BpmnPatchOperation.setAttribute(gateway.elementId(), "default", defaultFlowId));
    }
  }

  @Component
  static class ServiceTaskNoRetryRule implements BpmnAntiPatternRule {
    private static final String BPMN_NS = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    private static final String ZEEBE_NS = "http://camunda.org/schema/zeebe/1.0";
    private static final String DEFAULT_RETRIES = "3";

    private static final AntiPatternSpec SPEC =
        new AntiPatternSpec(
            "SERVICE_TASK_NO_RETRY",
            "Service task thiếu retry config",
            "zeebe:taskDefinition không khai báo attribute 'retries'. Zeebe dùng "
                + "default 0 → job fail một lần là mở incident ngay, không retry được.",
            AntiPatternSeverity.LOW);

    @Override
    public AntiPatternSpec spec() {
      return SPEC;
    }

    @Override
    public List<AntiPatternDetection> detect(BpmnSnapshot snapshot) {
      return snapshot.serviceTasks().stream()
          .filter(t -> t.retries() == null || t.retries() <= 0)
          .map(t ->
              new AntiPatternDetection(
                  SPEC,
                  t.elementId(),
                  t.elementName(),
                  "Service task '"
                      + safe(t.elementId())
                      + "' (topic="
                      + safe(t.topicName())
                      + ") không khai báo retries",
                  "Sửa zeebe:taskDefinition của '" + t.elementId() + "' thêm retries=\"3\""))
          .toList();
    }

    @Override
    public List<BpmnPatchOperation> patch(BpmnSnapshot snapshot, AntiPatternDetection detection) {
      return List.of(
          BpmnPatchOperation.setAttributeOnChild(
              detection.elementId(),
              List.of(
                  new BpmnPatchOperation.WrapperSpec(BPMN_NS, "extensionElements"),
                  new BpmnPatchOperation.WrapperSpec(ZEEBE_NS, "taskDefinition")),
              "retries",
              DEFAULT_RETRIES));
    }
  }

  @Component
  static class MultiInstanceCompletionRule implements BpmnAntiPatternRule {
    private static final AntiPatternSpec SPEC =
        new AntiPatternSpec(
            "MULTI_INSTANCE_NO_COMPLETION_CONDITION",
            "Multi-instance thiếu completion condition",
            "multiInstanceLoopCharacteristics không có <completionCondition>. Vòng lặp "
                + "chỉ kết thúc khi tất cả instance hoàn thành — có thể mất nhiều giờ.",
            AntiPatternSeverity.MEDIUM);

    @Override
    public AntiPatternSpec spec() {
      return SPEC;
    }

    @Override
    public List<AntiPatternDetection> detect(BpmnSnapshot snapshot) {
      return snapshot.multiInstances().stream()
          .filter(mi -> !mi.hasCompletionCondition())
          .map(mi ->
              new AntiPatternDetection(
                  SPEC,
                  mi.parentElementId(),
                  mi.parentElementName(),
                  "Multi-instance tại '"
                      + safe(mi.parentElementId())
                      + "' (type="
                      + safe(mi.parentType())
                      + ") thiếu completionCondition",
                  "Thêm vào <bpmn:multiInstanceLoopCharacteristics> của '"
                      + safe(mi.parentElementId())
                      + "':\n<completionCondition>"
                      + "= nrOfCompletedInstances >= 1</completionCondition>"))
          .toList();
    }

    @Override
    public List<BpmnPatchOperation> patch(BpmnSnapshot snapshot, AntiPatternDetection detection) {
      return List.of(
          BpmnPatchOperation.insertChildWrapped(
              detection.elementId(),
              List.of(
                  new BpmnPatchOperation.WrapperSpec(
                      "http://www.omg.org/spec/BPMN/20100524/MODEL",
                      "multiInstanceLoopCharacteristics")),
              "http://www.omg.org/spec/BPMN/20100524/MODEL",
              "completionCondition",
              Map.of(),
              "= nrOfCompletedInstances >= 1"));
    }
  }

  @Component
  static class SubprocessDepthRule implements BpmnAntiPatternRule {
    private static final AntiPatternSpec SPEC =
        new AntiPatternSpec(
            "SUBPROCESS_DEEP_NESTING",
            "Subprocess lồng quá sâu",
            "Subprocess lồng >3 cấp làm variable scope khó theo dõi, timeline khó đọc, "
                + "và debugging incident tốn thời gian.",
            AntiPatternSeverity.LOW);
    private static final int MAX_DEPTH = 3;

    @Override
    public AntiPatternSpec spec() {
      return SPEC;
    }

    @Override
    public List<AntiPatternDetection> detect(BpmnSnapshot snapshot) {
      if (snapshot.maxSubprocessDepth() <= MAX_DEPTH) return List.of();
      return snapshot.subprocesses().stream()
          .filter(s -> s.depth() > MAX_DEPTH)
          .map(s ->
              new AntiPatternDetection(
                  SPEC,
                  s.elementId(),
                  s.elementName(),
                  "Subprocess '"
                      + safe(s.elementId())
                      + "' lồng cấp "
                      + s.depth()
                      + " (ngưỡng "
                      + MAX_DEPTH
                      + ")",
                  "Cân nhắc tách subprocess ra process definition riêng hoặc flatten "
                      + "cấu trúc. Nếu cần giữ nguyên, đảm bảo variable naming rõ ràng "
                      + "để tránh shadowing."))
          .toList();
    }
  }

  @Component
  static class BoundaryTimerInterruptRule implements BpmnAntiPatternRule {
    private static final AntiPatternSpec SPEC =
        new AntiPatternSpec(
            "BOUNDARY_TIMER_NO_EXPLICIT_INTERRUPT",
            "Boundary timer không khai báo rõ interrupt behavior",
            "boundaryEvent timer không khai báo attribute 'cancelActivity'. Default là true "
                + "(interrupting) — nếu ý định là non-interrupting (reminder), cần khai báo "
                + "cancelActivity=\"false\" để tránh hiểu nhầm.",
            AntiPatternSeverity.LOW);

    @Override
    public AntiPatternSpec spec() {
      return SPEC;
    }

    @Override
    public List<AntiPatternDetection> detect(BpmnSnapshot snapshot) {
      return snapshot.boundaryTimers().stream()
          .filter(bt -> !bt.cancelActivityExplicit())
          .map(bt ->
              new AntiPatternDetection(
                  SPEC,
                  bt.elementId(),
                  bt.elementName(),
                  "Boundary timer '"
                      + safe(bt.elementId())
                      + "' không khai báo "
                      + "cancelActivity — default interrupting=true",
                  "Thêm attribute cancelActivity=\"true\" (hoặc \"false\" nếu là "
                      + "reminder) vào <bpmn:boundaryEvent id=\""
                      + safe(bt.elementId())
                      + "\">"))
          .toList();
    }

    @Override
    public List<BpmnPatchOperation> patch(BpmnSnapshot snapshot, AntiPatternDetection detection) {
      return List.of(
          BpmnPatchOperation.setAttribute(detection.elementId(), "cancelActivity", "true"));
    }
  }

  private static String safe(String s) {
    return s == null ? "" : s;
  }

  static {
    Objects.requireNonNull(MessageEventCorrelationRule.SPEC);
  }
}
