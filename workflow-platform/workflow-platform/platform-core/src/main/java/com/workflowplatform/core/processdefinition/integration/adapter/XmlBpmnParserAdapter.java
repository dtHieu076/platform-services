package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.integration.BpmnParserPort;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@Component
public class XmlBpmnParserAdapter implements BpmnParserPort {

  @Override
  public ParsedBpmn parse(String bpmnContent) {
    try {
      Document document = createSafeDocument(bpmnContent);
      Element processElement = findProcessElement(document);

      String processId =
          normalizeRequiredAttribute(processElement, "id", "Phần tử <process> thiếu thuộc tính id");
      String processName = normalizeOptionalAttribute(processElement, "name");
      if (processName == null) {
        processName = processId;
      }

      List<ParsedServiceTask> serviceTasks = parseServiceTasks(document);
      return new ParsedBpmn(processId, processName, serviceTasks);
    } catch (BusinessException exception) {
      throw exception;
    } catch (Exception exception) {
      throw BusinessException.of(
          ErrorCode.BPMN_INVALID_SYNTAX,
          "Lỗi phân tích cú pháp BPMN XML: " + exception.getMessage());
    }
  }

  private Element findProcessElement(Document document) {
    NodeList processNodes = document.getElementsByTagNameNS("*", "process");
    if (processNodes.getLength() == 0) {
      processNodes = document.getElementsByTagName("process");
    }
    if (processNodes.getLength() == 0) {
      throw BusinessException.of(
          ErrorCode.BPMN_INVALID_SYNTAX, "Không tìm thấy phần tử <process> trong tệp BPMN");
    }
    return (Element) processNodes.item(0);
  }

  private List<ParsedServiceTask> parseServiceTasks(Document document) {
    NodeList serviceTaskNodes = document.getElementsByTagNameNS("*", "serviceTask");
    if (serviceTaskNodes.getLength() == 0) {
      serviceTaskNodes = document.getElementsByTagName("serviceTask");
    }

    List<ParsedServiceTask> serviceTasks = new ArrayList<>();
    for (int index = 0; index < serviceTaskNodes.getLength(); index++) {
      Element element = (Element) serviceTaskNodes.item(index);
      String elementId =
          normalizeRequiredAttribute(element, "id", "Service Task thiếu thuộc tính id");
      String elementName = normalizeOptionalAttribute(element, "name");
      String topicName = findTopicName(element, elementId);
      serviceTasks.add(new ParsedServiceTask(elementId, elementName, topicName));
    }
    return List.copyOf(serviceTasks);
  }

  private String findTopicName(Element serviceTaskElement, String elementId) {
    NodeList taskDefinitionNodes = serviceTaskElement.getElementsByTagNameNS("*", "taskDefinition");
    if (taskDefinitionNodes.getLength() == 0) {
      taskDefinitionNodes = serviceTaskElement.getElementsByTagName("taskDefinition");
    }
    for (int index = 0; index < taskDefinitionNodes.getLength(); index++) {
      Element def = (Element) taskDefinitionNodes.item(index);
      String topicName = normalizeOptionalAttribute(def, "type");
      if (topicName != null) {
        return topicName;
      }
    }
    throw BusinessException.of(
        ErrorCode.BPMN_INVALID_SYNTAX,
        "Service Task '" + elementId + "' thiếu Job Type (Topic) trong zeebe:taskDefinition");
  }

  private String normalizeRequiredAttribute(
      Element element, String attributeName, String errorMessage) {
    String value = normalizeOptionalAttribute(element, attributeName);
    if (value == null) {
      throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, errorMessage);
    }
    return value;
  }

  private String normalizeOptionalAttribute(Element element, String attributeName) {
    if (!element.hasAttribute(attributeName)) {
      return null;
    }
    String value = element.getAttribute(attributeName);
    if (value == null) {
      return null;
    }
    String normalized = value.trim();
    return normalized.isEmpty() ? null : normalized;
  }

  /** Package-private để XmlBpmnValidatorAdapter tái sử dụng. */
  static Document createSafeDocument(String xml) throws Exception {
    if (xml == null || xml.isBlank()) {
      throw BusinessException.of(
          ErrorCode.BPMN_INVALID_SYNTAX, "Nội dung BPMN không được để trống");
    }

    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    factory.setXIncludeAware(false);
    factory.setExpandEntityReferences(false);
    factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
    factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
    factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
    factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

    DocumentBuilder builder = factory.newDocumentBuilder();
    return builder.parse(new InputSource(new StringReader(xml)));
  }
}
