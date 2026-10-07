package com.workflowplatform.core.platform.workflowengine.zeebe.export.wiring;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportSignaturePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.security.HmacZeebeExportSignatureAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeebeExportSecurityConfig {

  private static final Logger log = LoggerFactory.getLogger(ZeebeExportSecurityConfig.class);

  @Bean
  ZeebeExportSignaturePort zeebeExportSignaturePort(
      @Value("${platform.zeebe.webhook-secret:}") String secret) {

    boolean signatureVerificationEnabled = secret != null && !secret.isBlank();

    if (signatureVerificationEnabled) {
      log.info(
          "zeebe_export_signature_verification_enabled"
              + " algorithm=HmacSHA256"
              + " header=X-Zeebe-Signature");
    } else {
      log.warn(
          "zeebe_export_signature_verification_disabled"
              + " reason=platform.zeebe.webhook-secret-is-blank");
    }

    return new HmacZeebeExportSignatureAdapter(secret);
  }
}
