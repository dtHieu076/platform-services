package com.workflowplatform.core.inboundwebhook.integration.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import com.workflowplatform.core.inboundwebhook.integration.port.SignatureVerifierPort;
import com.workflowplatform.core.platform.security.crypto.HmacSigner;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * PayOS: signature = HMAC-SHA256(canonical, checksumKey). Canonical = các cặp key=value của object
 * `data`, sort alphabetically, nối bằng `&`.
 *
 * <p><b>Chữ ký nằm trong BODY field top-level `signature`</b> — KHÔNG phải header.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PayosSignatureAdapter implements SignatureVerifierPort {

  private final HmacSigner hmacSigner;
  private final ObjectMapper objectMapper;

  @Override
  public String provider() {
    return "payos";
  }

  @Override
  public boolean verify(
      WebhookEndpointEntity endpoint, String rawBody, String signature, String signatureHeader) {

    if (endpoint == null || rawBody == null || rawBody.isBlank()) {
      return false;
    }

    try {
      JsonNode root = objectMapper.readTree(rawBody);
      JsonNode data = root.path("data");
      if (data.isMissingNode() || !data.isObject()) {
        log.warn("payos_signature_skip reason=missing_data_field");
        return false;
      }

      String bodySignature = root.path("signature").asText(null);
      String effective = firstNonBlank(bodySignature, signature);
      if (effective == null) {
        log.warn("payos_signature_skip reason=missing_signature");
        return false;
      }

      String canonical = buildCanonical(data);
      String secret = endpoint.getChecksumKeyEncrypted();

      String expected = hmacSigner.sign(canonical, secret);
      boolean valid = expected.equalsIgnoreCase(effective.trim());

      if (!valid) {
        log.warn(
            "payos_signature_mismatch keyPrefix={} canonical={} expected={} received={}",
            endpoint.getChecksumKeyPrefix(),
            canonical,
            expected,
            effective.trim());
      }
      return valid;
    } catch (Exception e) {
      log.warn("payos_signature_verify_failed error={}", e.getMessage());
      return false;
    }
  }

  private static String firstNonBlank(String a, String b) {
    if (a != null && !a.isBlank()) return a.trim();
    if (b != null && !b.isBlank()) return b.trim();
    return null;
  }

  private String buildCanonical(JsonNode data) {
    TreeMap<String, String> sorted = new TreeMap<>();
    Iterator<Map.Entry<String, JsonNode>> it = data.fields();
    while (it.hasNext()) {
      Map.Entry<String, JsonNode> entry = it.next();
      JsonNode value = entry.getValue();

      String text;
      if (value == null || value.isNull()) {
        text = "";
      } else if (value.isTextual()) {
        text = value.asText();
      } else if (value.isNumber()) {
        text = value.asText();
      } else if (value.isBoolean()) {
        text = String.valueOf(value.asBoolean());
      } else {
        text = value.toString();
      }

      sorted.put(entry.getKey(), text);
    }

    StringBuilder sb = new StringBuilder();
    boolean first = true;
    for (Map.Entry<String, String> e : sorted.entrySet()) {
      if (!first) sb.append('&');
      sb.append(e.getKey()).append('=').append(e.getValue());
      first = false;
    }
    return sb.toString();
  }
}
