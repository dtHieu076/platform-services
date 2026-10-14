package com.workflowplatform.core.inboundwebhook.integration.adapter;

import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import com.workflowplatform.core.inboundwebhook.integration.port.SignatureVerifierPort;
import com.workflowplatform.core.platform.security.crypto.HmacSigner;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Stripe: header dạng `t=1673000000,v1=signature_hex,...` Signed payload = "{timestamp}.{rawBody}"
 * HMAC-SHA256 với secret. Tolerance mặc định 5 phút để chống replay.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StripeSignatureAdapter implements SignatureVerifierPort {

  private static final Duration TOLERANCE = Duration.ofMinutes(5);

  private final HmacSigner hmacSigner;

  @Override
  public String provider() {
    return "stripe";
  }

  @Override
  public boolean verify(
      WebhookEndpointEntity endpoint, String rawBody, String signature, String signatureHeader) {

    if (endpoint == null || rawBody == null || signature == null || signature.isBlank()) {
      return false;
    }

    Map<String, String> parsed = parseStripeHeader(signature);
    String timestamp = parsed.get("t");
    String v1 = parsed.get("v1");

    if (timestamp == null || v1 == null) {
      log.warn("stripe_signature_invalid_format header={}", signature);
      return false;
    }

    // Replay protection
    try {
      long eventEpoch = Long.parseLong(timestamp);
      Instant eventTime = Instant.ofEpochSecond(eventEpoch);
      Instant now = Instant.now();
      if (Duration.between(eventTime, now).abs().compareTo(TOLERANCE) > 0) {
        log.warn("stripe_signature_out_of_tolerance eventTime={} now={}", eventTime, now);
        return false;
      }
    } catch (NumberFormatException e) {
      return false;
    }

    String signedPayload = timestamp + "." + rawBody;
    String secret = endpoint.getChecksumKeyEncrypted();
    return hmacSigner.verify(signedPayload, secret, v1);
  }

  private Map<String, String> parseStripeHeader(String header) {
    Map<String, String> result = new HashMap<>();
    for (String part : header.split(",")) {
      int idx = part.indexOf('=');
      if (idx > 0) {
        result.put(part.substring(0, idx).trim(), part.substring(idx + 1).trim());
      }
    }
    return result;
  }
}
