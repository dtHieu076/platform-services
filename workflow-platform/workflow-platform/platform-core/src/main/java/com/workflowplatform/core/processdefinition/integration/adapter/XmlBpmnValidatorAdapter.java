package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.dto.response.ValidateBpmnResponse;
import com.workflowplatform.core.processdefinition.integration.BpmnParserPort;
import com.workflowplatform.core.processdefinition.integration.BpmnValidatorPort;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

@Component
@RequiredArgsConstructor
public class XmlBpmnValidatorAdapter implements BpmnValidatorPort {

  private final BpmnParserPort parser;

  @Override
  public ValidateBpmnResponse validate(String bpmnContent) {
    List<String> errors = new ArrayList<>();
    List<String> warnings = new ArrayList<>();
    String processId = null;

    try {
      Document doc = XmlBpmnParserAdapter.createSafeDocument(bpmnContent);

      // 1. Kiểm tra <process>
      NodeList processNodes = doc.getElementsByTagNameNS("*", "process");
      if (processNodes.getLength() == 0) {
        processNodes = doc.getElementsByTagName("process");
      }
      if (processNodes.getLength() == 0) {
        errors.add("Tệp BPMN thiếu phần tử định nghĩa quy trình <process>");
        return ValidateBpmnResponse.failure(null, errors, warnings);
      }

      Element processElement = (Element) processNodes.item(0);
      processId = processElement.getAttribute("id");
      if (processId == null || processId.isBlank()) {
        errors.add("Phần tử <process> thiếu thuộc tính id (bpmn_process_id)");
      }

      // Tập hợp ID các node để check Sequence Flow
      Set<String> nodeIds = new HashSet<>();
      NodeList allElements = doc.getElementsByTagName("*");
      for (int i = 0; i < allElements.getLength(); i++) {
        Element el = (Element) allElements.item(i);
        if (el.hasAttribute("id")) {
          nodeIds.add(el.getAttribute("id"));
        }
      }

      // 2. Service Tasks phải có job type / topic (BR-006, US-001 Scenario 3)
      NodeList serviceTasks = doc.getElementsByTagNameNS("*", "serviceTask");
      for (int i = 0; i < serviceTasks.getLength(); i++) {
        Element task = (Element) serviceTasks.item(i);
        String taskId = task.getAttribute("id");

        NodeList taskDefs = task.getElementsByTagNameNS("*", "taskDefinition");
        boolean hasType = false;
        for (int j = 0; j < taskDefs.getLength(); j++) {
          Element def = (Element) taskDefs.item(j);
          if (def.hasAttribute("type") && !def.getAttribute("type").isBlank()) {
            hasType = true;
            break;
          }
        }
        if (!hasType) {
          errors.add(
              "Service Task '"
                  + taskId
                  + "' thiếu khai báo Job Type (Topic) qua zeebe:taskDefinition");
        }
      }

      // 3. Sequence Flows không đứt gãy
      NodeList sequenceFlows = doc.getElementsByTagNameNS("*", "sequenceFlow");
      for (int i = 0; i < sequenceFlows.getLength(); i++) {
        Element flow = (Element) sequenceFlows.item(i);
        String flowId = flow.getAttribute("id");
        String sourceRef = flow.getAttribute("sourceRef");
        String targetRef = flow.getAttribute("targetRef");

        if (!nodeIds.contains(sourceRef)) {
          errors.add(
              "Sequence Flow '" + flowId + "' có sourceRef='" + sourceRef + "' không tồn tại");
        }
        if (!nodeIds.contains(targetRef)) {
          errors.add(
              "Sequence Flow '" + flowId + "' có targetRef='" + targetRef + "' không tồn tại");
        }
      }

      // 4. FEEL Expressions trong Condition Expression (US-009 Scenario 3)
      //    FEEL dùng '=' cho phép so sánh bằng — KHÔNG phải '=='.
      NodeList conditionExpressions = doc.getElementsByTagNameNS("*", "conditionExpression");
      for (int i = 0; i < conditionExpressions.getLength(); i++) {
        Element cond = (Element) conditionExpressions.item(i);
        String expr = cond.getTextContent();
        if (expr != null && !expr.isBlank()) {
          String trimmed = expr.trim();
          if (!trimmed.startsWith("=")) {
            errors.add(
                "FEEL expression trong điều kiện rẽ nhánh phải bắt đầu bằng "
                    + "dấu '=': '"
                    + expr
                    + "'");
          }
        }
      }

      // 5. Message catch events (intermediateCatchEvent / boundaryEvent) phải
      //    có đúng 1 zeebe:subscription bên trong <bpmn:message> được tham chiếu.
      //    Start event KHÔNG cần — chỉ correlate instance mới.
      NodeList messageDefs = doc.getElementsByTagNameNS("*", "messageEventDefinition");
      for (int i = 0; i < messageDefs.getLength(); i++) {
        Element def = (Element) messageDefs.item(i);
        Node parentNode = def.getParentNode();
        if (!(parentNode instanceof Element owner)) {
          continue;
        }
        String ownerType = owner.getLocalName();
        if (!"intermediateCatchEvent".equals(ownerType) && !"boundaryEvent".equals(ownerType)) {
          continue;
        }
        String ref = def.getAttribute("messageRef");
        if (ref == null || ref.isBlank()) {
          continue;
        }
        validateMessageSubscription(doc, ref, owner.getAttribute("id"), errors);
      }

      // 6. receiveTask: messageRef là attribute trực tiếp trên thẻ <receiveTask>.
      NodeList receiveTasks = doc.getElementsByTagNameNS("*", "receiveTask");
      for (int i = 0; i < receiveTasks.getLength(); i++) {
        Element task = (Element) receiveTasks.item(i);
        String ref = task.getAttribute("messageRef");
        if (ref == null || ref.isBlank()) {
          continue;
        }
        validateMessageSubscription(doc, ref, task.getAttribute("id"), errors);
      }

    } catch (Exception ex) {
      errors.add("Lỗi cú pháp XML không hợp lệ: " + ex.getMessage());
    }

    if (!errors.isEmpty()) {
      return ValidateBpmnResponse.failure(processId, errors, warnings);
    }

    BpmnParserPort.ParsedBpmn parsedBpmn = parser.parse(bpmnContent);

    List<ValidateBpmnResponse.BpmnServiceTaskResponse> serviceTasks =
        parsedBpmn.serviceTasks().stream()
            .map(
                t ->
                    new ValidateBpmnResponse.BpmnServiceTaskResponse(
                        t.elementId(), t.elementName(), t.topicName()))
            .toList();

    List<ValidateBpmnResponse.BpmnMessageEventResponse> messageEvents =
        parsedBpmn.messageEvents().stream()
            .map(
                e ->
                    new ValidateBpmnResponse.BpmnMessageEventResponse(
                        e.elementId(),
                        e.elementName(),
                        e.messageName(),
                        e.correlationKeyExpr(),
                        e.elementType()))
            .toList();

    return ValidateBpmnResponse.success(processId, warnings, serviceTasks, messageEvents);
  }

  /**
   * Validate message subscription theo yêu cầu deploy của Zeebe.
   *
   * <p>Zeebe báo lỗi <em>"Must have exactly one zeebe:subscription extension element"</em> khi
   * message tham chiếu bởi catch/boundary/receive không có đúng 1 subscription. Subscription phải
   * nằm trong {@code <bpmn:message>}, không phải trong event.
   */
  private void validateMessageSubscription(
      Document document, String messageRef, String ownerId, List<String> errors) {

    NodeList messages = document.getElementsByTagNameNS("*", "message");
    Element target = null;
    for (int i = 0; i < messages.getLength(); i++) {
      Element msg = (Element) messages.item(i);
      if (messageRef.equals(msg.getAttribute("id"))) {
        target = msg;
        break;
      }
    }

    if (target == null) {
      errors.add(
          "Message '"
              + messageRef
              + "' (referenced by '"
              + ownerId
              + "') không tồn tại trong BPMN");
      return;
    }

    // Đếm zeebe:subscription là con của <bpmn:extensionElements> trong <bpmn:message>.
    int subscriptionCount = 0;
    NodeList children = target.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node child = children.item(i);
      if (child.getNodeType() != Node.ELEMENT_NODE) {
        continue;
      }
      if (!"extensionElements".equals(child.getLocalName())) {
        continue;
      }
      Element ext = (Element) child;
      subscriptionCount += ext.getElementsByTagNameNS("*", "subscription").getLength();
    }

    if (subscriptionCount != 1) {
      errors.add(
          "Message '"
              + messageRef
              + "' (referenced by '"
              + ownerId
              + "') phải có đúng 1 zeebe:subscription với correlationKey trong thẻ"
              + " <bpmn:message>, hiện có "
              + subscriptionCount);
    }
  }
}
