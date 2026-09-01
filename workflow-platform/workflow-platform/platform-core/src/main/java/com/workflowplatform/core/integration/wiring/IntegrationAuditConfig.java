package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.integration.application.port.out.IntegrationAuditPort;
import com.workflowplatform.core.integration.infrastructure.audit.IntegrationAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationAuditConfig {

    @Bean
    public IntegrationAuditPort integrationAuditPort(AuditLogWriter auditLogWriter) {
        return new IntegrationAuditAdapter(auditLogWriter);
    }
}
