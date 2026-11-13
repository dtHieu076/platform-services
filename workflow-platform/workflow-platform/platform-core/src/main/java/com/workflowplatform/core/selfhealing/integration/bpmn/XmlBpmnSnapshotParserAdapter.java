package com.workflowplatform.core.selfhealing.integration.bpmn;

import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;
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
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@Component
public class XmlBpmnSnapshotParserAdapter implements BpmnSnapshotParserPort {

  @Override
  public BpmnSnapshot parse(String bpmnXml) {
    try {
      Document doc = safeParse(bpmnXml);
      Element process = findFirst(doc, "process");
      if (process == null) {
        throw BusinessException.of(
            ErrorCode.BPMN_INVALID_SYNTAX, "Không tìm thấy phần tử <process> trong BPMN");
      }

      String processId = trimOrNull(process.getAttribute("id"));
      String processName = trimOrNull(process.getAttribute("name"));
      if (processName == null) {
        processName = processId;
      }

      List<BpmnSnapshot.SubprocessInfo> subprocesses = parseSubprocesses(process);
      int maxDepth =
          subprocesses.stream().mapToInt(BpmnSnapshot.SubprocessInfo::depth).max().orElse(0);

      return new BpmnSnapshot(
          processId,
          processName,
          parseServiceTasks(doc),
          parseGateways(doc),
          parseMultiInstances(doc),
          parseMessageEvents(doc),
          parseBoundaryTimers(doc),
          subprocesses,
          maxDepth);

    } catch (BusinessException e) {
      throw e;
    } catch (Exception e) {
      throw BusinessException.of(
          ErrorCode.BPMN_INVALID_SYNTAX, "Lỗi phân tích BPMN XML: " + e.getMessage());
    }
  }

  private static List<BpmnSnapshot.ServiceTaskInfo> parseServiceTasks(Document doc) {
    List<BpmnSnapshot.ServiceTaskInfo> out = new ArrayList<>();
    NodeList tasks = doc.getElementsByTagNameNS("*", "serviceTask");
    for (int i = 0; i < tasks.getLength(); i++) {
      Element task = (Element) tasks.item(i);
      String elementId = trimOrNull(task.getAttribute("id"));
      if (elementId == null) continue;
      String elementName = trimOrNull(task.getAttribute("name"));
      String topicName = null;
      Integer retries = null;
      NodeList defs = task.getElementsByTagNameNS("*", "taskDefinition");
      for (int j = 0; j < defs.getLength(); j++) {
        Element def = (Element) defs.item(j);
        if (topicName == null) topicName = trimOrNull(def.getAttribute("type"));
        if (retries == null) {
          String retriesRaw = trimOrNull(def.getAttribute("retries"));
          if (retriesRaw != null) {
            try {
              retries = Integer.parseInt(retriesRaw);
            } catch (NumberFormatException ignored) {
            }
          }
        }
      }
      out.add(new BpmnSnapshot.ServiceTaskInfo(elementId, elementName, topicName, retries));
    }
    return out;
  }

  private static List<BpmnSnapshot.GatewayInfo> parseGateways(Document doc) {
    List<BpmnSnapshot.GatewayInfo> out = new ArrayList<>();
    collectGateways(doc, "exclusiveGateway", "exclusive", out);
    collectGateways(doc, "inclusiveGateway", "inclusive", out);
    collectGateways(doc, "eventBasedGateway", "eventBased", out);
    return out;
  }

  private static void collectGateways(
      Document doc, String tag, String type, List<BpmnSnapshot.GatewayInfo> out) {
    NodeList nodes = doc.getElementsByTagNameNS("*", tag);
    for (int i = 0; i < nodes.getLength(); i++) {
      Element g = (Element) nodes.item(i);
      String elementId = trimOrNull(g.getAttribute("id"));
      if (elementId == null) continue;
      String elementName = trimOrNull(g.getAttribute("name"));
      boolean hasDefault = trimOrNull(g.getAttribute("default")) != null;
      List<String> outgoingFlowIds = parseOutgoingFlowIds(g);
      out.add(
          new BpmnSnapshot.GatewayInfo(elementId, elementName, type, hasDefault, outgoingFlowIds));
    }
  }

  private static List<String> parseOutgoingFlowIds(Element element) {
    List<String> result = new ArrayList<>();
    NodeList children = element.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node c = children.item(i);
      if (c instanceof Element ce && "outgoing".equals(ce.getLocalName())) {
        String text = trimOrNull(ce.getTextContent());
        if (text != null) result.add(text);
      }
    }
    return result;
  }

  private static List<BpmnSnapshot.MultiInstanceInfo> parseMultiInstances(Document doc) {
    List<BpmnSnapshot.MultiInstanceInfo> out = new ArrayList<>();
    NodeList nodes = doc.getElementsByTagNameNS("*", "multiInstanceLoopCharacteristics");
    for (int i = 0; i < nodes.getLength(); i++) {
      Element mi = (Element) nodes.item(i);
      Node parent = mi.getParentNode();
      if (!(parent instanceof Element parentEl)) continue;
      String parentId = trimOrNull(parentEl.getAttribute("id"));
      String parentName = trimOrNull(parentEl.getAttribute("name"));
      String parentType = parentEl.getLocalName();
      boolean hasCompletion = firstChildNS(mi, "completionCondition") != null;
      out.add(new BpmnSnapshot.MultiInstanceInfo(parentId, parentName, parentType, hasCompletion));
    }
    return out;
  }

  private static List<BpmnSnapshot.MessageEventInfo> parseMessageEvents(Document doc) {
    List<BpmnSnapshot.MessageEventInfo> out = new ArrayList<>();
    collectMessageEventsWithDefinition(doc, "intermediateCatchEvent", out);
    collectMessageEventsWithDefinition(doc, "boundaryEvent", out);
    collectMessageEventsWithDefinition(doc, "startEvent", out);
    NodeList receiveTasks = doc.getElementsByTagNameNS("*", "receiveTask");
    for (int i = 0; i < receiveTasks.getLength(); i++) {
      Element task = (Element) receiveTasks.item(i);
      String messageRef = trimOrNull(task.getAttribute("messageRef"));
      if (messageRef == null) continue;
      String elementId = trimOrNull(task.getAttribute("id"));
      if (elementId == null) continue;
      out.add(
          new BpmnSnapshot.MessageEventInfo(
              elementId,
              trimOrNull(task.getAttribute("name")),
              findMessageName(doc, messageRef),
              messageRef,
              findCorrelationKey(doc, messageRef),
              "receiveTask"));
    }
    return out;
  }

  private static void collectMessageEventsWithDefinition(
      Document doc, String tag, List<BpmnSnapshot.MessageEventInfo> out) {
    NodeList nodes = doc.getElementsByTagNameNS("*", tag);
    for (int i = 0; i < nodes.getLength(); i++) {
      Element el = (Element) nodes.item(i);
      Element msgDef = firstChildNS(el, "messageEventDefinition");
      if (msgDef == null) continue;
      String messageRef = trimOrNull(msgDef.getAttribute("messageRef"));
      if (messageRef == null) continue;
      String elementId = trimOrNull(el.getAttribute("id"));
      if (elementId == null) continue;
      out.add(
          new BpmnSnapshot.MessageEventInfo(
              elementId,
              trimOrNull(el.getAttribute("name")),
              findMessageName(doc, messageRef),
              messageRef,
              findCorrelationKey(doc, messageRef),
              tag));
    }
  }

  private static String findMessageName(Document doc, String messageRef) {
    NodeList messages = doc.getElementsByTagNameNS("*", "message");
    for (int i = 0; i < messages.getLength(); i++) {
      Element msg = (Element) messages.item(i);
      if (messageRef.equals(msg.getAttribute("id"))) return trimOrNull(msg.getAttribute("name"));
    }
    return null;
  }

  private static String findCorrelationKey(Document doc, String messageRef) {
    NodeList messages = doc.getElementsByTagNameNS("*", "message");
    for (int i = 0; i < messages.getLength(); i++) {
      Element msg = (Element) messages.item(i);
      if (!messageRef.equals(msg.getAttribute("id"))) continue;
      NodeList subs = msg.getElementsByTagNameNS("*", "subscription");
      if (subs.getLength() == 0) return null;
      return trimOrNull(((Element) subs.item(0)).getAttribute("correlationKey"));
    }
    return null;
  }

  private static List<BpmnSnapshot.BoundaryTimerInfo> parseBoundaryTimers(Document doc) {
    List<BpmnSnapshot.BoundaryTimerInfo> out = new ArrayList<>();
    NodeList nodes = doc.getElementsByTagNameNS("*", "boundaryEvent");
    for (int i = 0; i < nodes.getLength(); i++) {
      Element el = (Element) nodes.item(i);
      if (firstChildNS(el, "timerEventDefinition") == null) continue;
      String elementId = trimOrNull(el.getAttribute("id"));
      if (elementId == null) continue;
      boolean explicit = el.hasAttribute("cancelActivity");
      String cancel = trimOrNull(el.getAttribute("cancelActivity"));
      out.add(
          new BpmnSnapshot.BoundaryTimerInfo(
              elementId,
              trimOrNull(el.getAttribute("name")),
              trimOrNull(el.getAttribute("attachedToRef")),
              explicit,
              cancel == null || !"false".equalsIgnoreCase(cancel)));
    }
    return out;
  }

  private static List<BpmnSnapshot.SubprocessInfo> parseSubprocesses(Element process) {
    List<BpmnSnapshot.SubprocessInfo> out = new ArrayList<>();
    walkSubprocesses(process, 0, out);
    return out;
  }

  private static void walkSubprocesses(
      Element parent, int depth, List<BpmnSnapshot.SubprocessInfo> out) {
    NodeList children = parent.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node child = children.item(i);
      if (!(child instanceof Element el)) continue;
      if ("subProcess".equals(el.getLocalName())) {
        String id = trimOrNull(el.getAttribute("id"));
        if (id != null) {
          out.add(
              new BpmnSnapshot.SubprocessInfo(id, trimOrNull(el.getAttribute("name")), depth + 1));
        }
        walkSubprocesses(el, depth + 1, out);
      } else {
        walkSubprocesses(el, depth, out);
      }
    }
  }

  private static Element findFirst(Document doc, String localName) {
    NodeList nodes = doc.getElementsByTagNameNS("*", localName);
    if (nodes.getLength() == 0) nodes = doc.getElementsByTagName(localName);
    return nodes.getLength() > 0 ? (Element) nodes.item(0) : null;
  }

  private static Element firstChildNS(Element parent, String localName) {
    NodeList children = parent.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node c = children.item(i);
      if (c instanceof Element e && localName.equals(e.getLocalName())) return e;
    }
    return null;
  }

  private static String trimOrNull(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }

  private static Document safeParse(String xml) throws Exception {
    if (xml == null || xml.isBlank()) {
      throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Nội dung BPMN trống");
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
