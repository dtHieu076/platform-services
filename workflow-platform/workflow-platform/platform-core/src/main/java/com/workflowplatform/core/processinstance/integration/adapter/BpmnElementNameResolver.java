package com.workflowplatform.core.processinstance.integration.adapter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.io.StringReader;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

@Component
@RequiredArgsConstructor
public class BpmnElementNameResolver {

  private final ProcessDefinitionBpmnAdapter bpmn;

  private final Cache<String, Map<String, String>> cache =
      Caffeine.newBuilder().maximumSize(500).expireAfterWrite(Duration.ofHours(24)).build();

  public String nameOf(UUID definitionId, Integer version, String elementId) {
    if (definitionId == null || version == null || elementId == null) return null;
    String key = definitionId + ":" + version;
    Map<String, String> names = cache.get(key, k -> parse(bpmn.getBpmnXml(definitionId, version)));

    if (names.isEmpty()) {
      return null;
    }

    return names.get(elementId);
  }

  public void warmup(UUID definitionId, Integer version) {
    if (definitionId == null || version == null || version <= 0) {
      return;
    }

    String key = definitionId + ":" + version;

    cache.get(key, k -> parse(bpmn.getBpmnXml(definitionId, version)));
  }

  private Map<String, String> parse(String xml) {
    if (xml == null || xml.isBlank()) return Map.of();
    try {
      var f = DocumentBuilderFactory.newInstance();
      f.setNamespaceAware(true);
      f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
      f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      var doc = f.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
      NodeList all = doc.getElementsByTagName("*");
      Map<String, String> m = new HashMap<>();
      for (int i = 0; i < all.getLength(); i++) {
        Element e = (Element) all.item(i);
        if (!e.getAttribute("id").isEmpty() && !e.getAttribute("name").isEmpty()) {
          m.put(e.getAttribute("id"), e.getAttribute("name"));
        }
      }
      return m;
    } catch (Exception ex) {
      return Map.of();
    }
  }
}
