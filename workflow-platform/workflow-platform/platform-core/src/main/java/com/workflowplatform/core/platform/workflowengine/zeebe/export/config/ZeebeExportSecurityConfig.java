package com.workflowplatform.core.platform.workflowengine.zeebe.export.config;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.SignaturePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.HmacSignatureAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeebeExportSecurityConfig {

  @Bean
  SignaturePort signaturePort(
      @Value("${platform.zeebe.webhook-secret:}") String secret) {
    return new HmacSignatureAdapter(secret);
  }
}
