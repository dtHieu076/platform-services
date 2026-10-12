package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.SignaturePort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HmacSignatureAdapter implements SignaturePort {

  private static final Logger log = LoggerFactory.getLogger(HmacSignatureAdapter.class);

  private final String secret;

  public HmacSignatureAdapter(String secret) {
    this.secret = secret;
    boolean enabled = secret != null && !secret.isBlank();
    if (enabled) {
      log.info(
          "zeebe_export_signature_verification_enabled algorithm=HmacSHA256"
              + " header=X-Zeebe-Signature");
    } else {
      log.warn(
          "zeebe_export_signature_verification_disabled"
              + " reason=platform.zeebe.webhook-secret-is-blank");
    }
  }

  @Override
  public boolean verify(String payload, String signature) {
    if (secret == null || secret.isBlank()) {
      return true;
    }
    if (signature == null || signature.isBlank()) {
      return false;
    }
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      String expected =
          HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
      return MessageDigest.isEqual(
          expected.getBytes(StandardCharsets.UTF_8),
          signature.getBytes(StandardCharsets.UTF_8));
    } catch (Exception ex) {
      return false;
    }
  }
}
