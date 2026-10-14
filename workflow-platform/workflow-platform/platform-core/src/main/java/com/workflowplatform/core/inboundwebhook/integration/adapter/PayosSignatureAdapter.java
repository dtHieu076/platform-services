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
 * PayOS: signature = HMAC-SHA256(canonical, checksumKey).
 *
 * <p>Canonical = các cặp key=value của object `data` trong payload, sort key alphabetically, nối
 * bằng `&`. Ví dụ: amount=500000&orderCode=12345&status=PAID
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

    if (endpoint == null || rawBody == null || signature == null || signature.isBlank()) {
      return false;
    }

    try {
      JsonNode root = objectMapper.readTree(rawBody);
      JsonNode data = root.path("data");
      if (data.isMissingNode() || !data.isObject()) {
        log.warn("payos_signature_skip reason=missing_data_field");
        return false;
      }

      String canonical = buildCanonical(data);
      String secret = endpoint.getChecksumKeyEncrypted();
      return hmacSigner.verify(canonical, secret, signature.trim());
    } catch (Exception e) {
      log.warn("payos_signature_verify_failed error={}", e.getMessage());
      return false;
    }
  }

  private String buildCanonical(JsonNode data) {
    // TreeMap để sort key alphabetically
    TreeMap<String, String> sorted = new TreeMap<>();
    Iterator<Map.Entry<String, JsonNode>> it = data.fields();
    while (it.hasNext()) {
      Map.Entry<String, JsonNode> entry = it.next();
      JsonNode value = entry.getValue();
      if (value == null || value.isNull()) {
        continue;
      }
      String text = value.isTextual() ? value.asText() : value.toString();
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
