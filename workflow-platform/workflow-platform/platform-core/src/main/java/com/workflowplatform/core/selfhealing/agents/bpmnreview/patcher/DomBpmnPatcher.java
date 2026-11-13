package com.workflowplatform.core.selfhealing.agents.bpmnreview.patcher;

import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnPatchOperation;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnPatchOperation.WrapperSpec;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@Component
public class DomBpmnPatcher implements BpmnPatcher {

  private static final String XMLNS_NS = "http://www.w3.org/2000/xmlns/";

  @Override
  public BpmnPatchResult apply(String bpmnXml, List<BpmnPatchOperation> operations) {
    if (operations == null || operations.isEmpty()) {
      return BpmnPatchResult.fail("NO_OPERATIONS", List.of());
    }
    try {
      Document doc = parse(bpmnXml);
      List<String> applied = new ArrayList<>();
      List<String> warnings = new ArrayList<>();

      for (BpmnPatchOperation op : operations) {
        switch (op.type()) {
          case SET_ATTRIBUTE -> applySetAttribute(doc, op, applied, warnings);
          case INSERT_CHILD -> applyInsertChild(doc, op, applied, warnings);
          case SET_ATTRIBUTE_ON_CHILD -> applySetAttributeOnChild(doc, op, applied, warnings);
        }
      }

      if (applied.isEmpty()) {
        return BpmnPatchResult.fail("NO_OPERATION_APPLIED", warnings);
      }
      return BpmnPatchResult.ok(serialize(doc), applied, warnings);

    } catch (Exception ex) {
      return BpmnPatchResult.fail("PATCH_FAILED: " + ex.getMessage(), List.of());
    }
  }

  // ─────────────────────────────────────────────────────────────

  private void applySetAttribute(
      Document doc, BpmnPatchOperation op, List<String> applied, List<String> warnings) {
    Element target = findByAnyId(doc, op.targetElementId());
    if (target == null) {
      warnings.add("element_not_found:" + op.targetElementId());
      return;
    }
    String attr = String.valueOf(op.params().get("attribute"));
    String value = String.valueOf(op.params().get("value"));
    target.setAttribute(attr, value);
    applied.add(op.describe());
  }

  private void applyInsertChild(
      Document doc, BpmnPatchOperation op, List<String> applied, List<String> warnings) {
    Element parent = findByAnyId(doc, op.targetElementId());
    if (parent == null) {
      warnings.add("parent_not_found:" + op.targetElementId());
      return;
    }

    String childNs = String.valueOf(op.params().get("namespace"));
    String childLocal = String.valueOf(op.params().get("localName"));
    String textContent = String.valueOf(op.params().getOrDefault("textContent", ""));

    @SuppressWarnings("unchecked")
    List<WrapperSpec> wrappers =
        op.params().get("wrappers") instanceof List<?> l
            ? l.stream().filter(x -> x instanceof WrapperSpec).map(x -> (WrapperSpec) x).toList()
            : List.of();

    Element current = parent;
    for (WrapperSpec w : wrappers) {
      Element existing = findChildByNs(current, w.namespace(), w.localName());
      if (existing == null) {
        String prefix = resolveOrDeclarePrefix(doc, w.namespace());
        Element created = doc.createElementNS(w.namespace(), prefix + ":" + w.localName());
        current.appendChild(created);
        current = created;
      } else {
        current = existing;
      }
    }

    if (findChildByNs(current, childNs, childLocal) != null) {
      warnings.add("child_already_exists:" + childLocal + "@" + op.targetElementId());
      return;
    }

    String prefix = resolveOrDeclarePrefix(doc, childNs);
    Element child = doc.createElementNS(childNs, prefix + ":" + childLocal);

    if (op.params().get("attributes") instanceof Map<?, ?> attrs) {
      attrs.forEach((k, v) -> child.setAttribute(String.valueOf(k), String.valueOf(v)));
    }
    if (!textContent.isEmpty()) {
      child.setTextContent(textContent);
    }
    current.appendChild(child);
    applied.add(op.describe());
  }

  // ─────────────────────────────────────────────────────────────

  private void applySetAttributeOnChild(
      Document doc, BpmnPatchOperation op, List<String> applied, List<String> warnings) {
    Element parent = findByAnyId(doc, op.targetElementId());
    if (parent == null) {
      warnings.add("parent_not_found:" + op.targetElementId());
      return;
    }

    @SuppressWarnings("unchecked")
    List<WrapperSpec> childPath =
        op.params().get("childPath") instanceof List<?> l
            ? l.stream().filter(x -> x instanceof WrapperSpec).map(x -> (WrapperSpec) x).toList()
            : List.of();

    Element current = parent;
    for (WrapperSpec spec : childPath) {
      Element next = findChildByNs(current, spec.namespace(), spec.localName());
      if (next == null) {
        warnings.add("child_not_found:" + spec.localName() + "@" + op.targetElementId());
        return;
      }
      current = next;
    }

    String attr = String.valueOf(op.params().get("attribute"));
    String value = String.valueOf(op.params().get("value"));
    current.setAttribute(attr, value);
    applied.add(op.describe());
  }

  private static Element findByAnyId(Document doc, String id) {
    NodeList all = doc.getElementsByTagName("*");
    for (int i = 0; i < all.getLength(); i++) {
      Node n = all.item(i);
      if (n instanceof Element e && id.equals(e.getAttribute("id"))) {
        return e;
      }
    }
    return null;
  }

  private static Element findChildByNs(Element parent, String ns, String localName) {
    NodeList children = parent.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node c = children.item(i);
      if (c instanceof Element e
          && ns.equals(e.getNamespaceURI())
          && localName.equals(e.getLocalName())) {
        return e;
      }
    }
    return null;
  }

  private static String resolveOrDeclarePrefix(Document doc, String ns) {
    Element root = doc.getDocumentElement();
    if (root != null) {
      NamedNodeMap attrs = root.getAttributes();
      for (int i = 0; i < attrs.getLength(); i++) {
        Node a = attrs.item(i);
        String name = a.getNodeName();
        if (name.startsWith("xmlns:") && ns.equals(a.getNodeValue())) {
          return name.substring("xmlns:".length());
        }
      }
    }
    String prefix = inferPrefix(ns);
    if (root != null) {
      root.setAttributeNS(XMLNS_NS, "xmlns:" + prefix, ns);
    }
    return prefix;
  }

  private static String inferPrefix(String ns) {
    if (ns.contains("camunda.org/schema/zeebe")) return "zeebe";
    if (ns.contains("omg.org/spec/BPMN")) return "bpmn";
    if (ns.contains("omg.org/spec/DMN")) return "dmn";
    return "ext";
  }

  private static Document parse(String xml) throws Exception {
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

  private static String serialize(Document doc) throws Exception {
    stripWhitespaceNodes(doc.getDocumentElement());
    Transformer t = TransformerFactory.newInstance().newTransformer();
    t.setOutputProperty(OutputKeys.INDENT, "yes");
    t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
    t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
    t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
    StringWriter sw = new StringWriter();
    t.transform(new DOMSource(doc), new StreamResult(sw));
    return sw.toString();
  }

  private static void stripWhitespaceNodes(Node node) {
    if (node.getNodeType() != Node.ELEMENT_NODE && node.getNodeType() != Node.DOCUMENT_NODE) {
      return;
    }

    // 1. Kiểm tra parent có phải mixed content (text node non-ws trực tiếp)?
    boolean hasRealText = false;
    NodeList children = node.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      Node c = children.item(i);
      if (c.getNodeType() == Node.TEXT_NODE || c.getNodeType() == Node.CDATA_SECTION_NODE) {
        String text = c.getTextContent();
        if (text != null && !text.trim().isEmpty()) {
          hasRealText = true;
          break;
        }
      }
    }

    // 2. Nếu mixed content → không strip tại node này, chỉ recurse element con
    if (hasRealText) {
      for (int i = 0; i < children.getLength(); i++) {
        Node c = children.item(i);
        if (c.getNodeType() == Node.ELEMENT_NODE) {
          stripWhitespaceNodes(c);
        }
      }
      return;
    }

    // 3. Element-only content → xoá hết whitespace-only text node, recurse element
    List<Node> toRemove = new ArrayList<>();
    for (int i = 0; i < children.getLength(); i++) {
      Node c = children.item(i);
      if (c.getNodeType() == Node.TEXT_NODE) {
        String text = c.getTextContent();
        if (text == null || text.trim().isEmpty()) {
          toRemove.add(c);
        }
      } else if (c.getNodeType() == Node.ELEMENT_NODE) {
        stripWhitespaceNodes(c);
      }
    }
    toRemove.forEach(node::removeChild);
  }
}
