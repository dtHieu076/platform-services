package com.workflowplatform.core.inboundwebhook.integration.adapter;

import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import com.workflowplatform.core.inboundwebhook.integration.port.SignatureVerifierPort;
import com.workflowplatform.core.platform.security.crypto.HmacSigner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Generic HMAC-SHA256: signature = HMAC(rawBody, checksumKey). */
@Slf4j
@Component
@RequiredArgsConstructor
public class HmacSha256SignatureAdapter implements SignatureVerifierPort {

  private final HmacSigner hmacSigner;

  @Override
  public String provider() {
    return "generic";
  }

  @Override
  public boolean verify(
      WebhookEndpointEntity endpoint, String rawBody, String signature, String signatureHeader) {

    if (endpoint == null || rawBody == null || signature == null || signature.isBlank()) {
      return false;
    }
    String secret = endpoint.getChecksumKeyEncrypted(); // caller đã decrypt
    return hmacSigner.verify(rawBody, secret, normalizeSignature(signature));
  }

  protected String normalizeSignature(String raw) {
    String trimmed = raw.trim();
    // Stripe-style "t=...,v1=..." không áp dụng cho generic
    return trimmed;
  }
}
