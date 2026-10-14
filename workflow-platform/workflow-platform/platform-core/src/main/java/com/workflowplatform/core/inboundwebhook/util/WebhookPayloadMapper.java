package com.workflowplatform.core.inboundwebhook.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Map payload JSON → variables workflow dựa trên mapping {variableName: dotPath}. Variable nào
 * không tìm thấy sẽ bị bỏ qua (không fail toàn bộ).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebhookPayloadMapper {

  private final ObjectMapper objectMapper;

  public Map<String, Object> map(String rawBody, Map<String, String> mapping) {
    if (mapping == null || mapping.isEmpty()) {
      return Map.of();
    }
    if (rawBody == null || rawBody.isBlank()) {
      return Map.of();
    }

    final JsonNode root;
    try {
      root = objectMapper.readTree(rawBody);
    } catch (Exception e) {
      throw new IllegalArgumentException("Invalid JSON payload: " + e.getMessage(), e);
    }

    Map<String, Object> result = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry : mapping.entrySet()) {
      String variableName = entry.getKey();
      String path = entry.getValue();

      JsonNode node = JsonPathExtractor.extract(root, path);
      if (node == null || node.isMissingNode() || node.isNull()) {
        log.debug("payload_mapping_skip variable={} path={} reason=not_found", variableName, path);
        continue;
      }

      Object value = toJavaValue(node);
      if (value != null) {
        result.put(variableName, value);
      }
    }
    return result;
  }

  private Object toJavaValue(JsonNode node) {
    if (node.isTextual()) return node.asText();
    if (node.isNumber()) {
      if (node.isIntegralNumber()) return node.asLong();
      return node.asDouble();
    }
    if (node.isBoolean()) return node.asBoolean();
    if (node.isObject() || node.isArray()) {
      return objectMapper.convertValue(node, Object.class);
    }
    if (node.isNull()) return null;
    return node.asText();
  }
}
