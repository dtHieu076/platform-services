package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.dto.response.VersionDiffResponse;
import com.workflowplatform.core.processdefinition.integration.BpmnDiffPort;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@Slf4j
@Component
public class XmlBpmnDiffAdapter implements BpmnDiffPort {

  @Override
  public VersionDiffResponse diff(
      int fromVersion, String fromBpmnContent, int toVersion, String toBpmnContent) {
    try {
      Map<String, String> from = parseElements(fromBpmnContent);
      Map<String, String> to = parseElements(toBpmnContent);

      List<String> added = new ArrayList<>();
      List<String> removed = new ArrayList<>();
      List<String> modified = new ArrayList<>();

      for (String id : to.keySet()) {
        if (!from.containsKey(id)) {
          added.add(id + " (" + to.get(id) + ")");
        } else if (!from.get(id).equals(to.get(id))) {
          modified.add(id + " (" + from.get(id) + " → " + to.get(id) + ")");
        }
      }
      for (String id : from.keySet()) {
        if (!to.containsKey(id)) {
          removed.add(id + " (" + from.get(id) + ")");
        }
      }

      return new VersionDiffResponse(
          fromVersion,
          toVersion,
          List.copyOf(added),
          List.copyOf(removed),
          List.copyOf(modified),
          List.of());
    } catch (Exception ex) {
      log.warn("bpmn_diff_failed error={}", ex.getMessage());
      return new VersionDiffResponse(
          fromVersion, toVersion, List.of(), List.of(), List.of(), List.of());
    }
  }

  private Map<String, String> parseElements(String xml) throws Exception {
    if (xml == null || xml.isBlank()) return Map.of();
    Document doc = createSafeDocument(xml);

    Map<String, String> out = new LinkedHashMap<>();
    NodeList all = doc.getElementsByTagName("*");
    for (int i = 0; i < all.getLength(); i++) {
      Element el = (Element) all.item(i);
      String id = el.getAttribute("id");
      if (id == null || id.isBlank()) continue;
      String name = el.getAttribute("name");
      String type = el.getLocalName() != null ? el.getLocalName() : el.getTagName();
      String desc = type + (name != null && !name.isBlank() ? ": " + name : "");
      out.put(id, desc);
    }
    return out;
  }

  private static Document createSafeDocument(String xml) throws Exception {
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
