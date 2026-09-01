package com.workflowplatform.core.platform.workflowengine.zeebe.export.wiring;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportSignaturePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.security.HmacZeebeExportSignatureAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeebeExportSecurityConfig {
    @Bean ZeebeExportSignaturePort zeebeExportSignaturePort(@Value("${workflow-platform.zeebe-export.secret:}") String secret) { return new HmacZeebeExportSignatureAdapter(secret); }
}
