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
          } else if (trimmed.contains(" = ")
              && !trimmed.contains(" == ")
              && !trimmed.contains(" >= ")
              && !trimmed.contains(" <= ")
              && !trimmed.contains(" != ")) {
            warnings.add(
                "Phát hiện biểu thức so sánh có thể sai cú pháp FEEL: "
                    + "dùng '==' thay vì '=' tại: '"
                    + expr
                    + "'");
          }
        }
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

    return ValidateBpmnResponse.success(processId, warnings, serviceTasks);
  }
}
