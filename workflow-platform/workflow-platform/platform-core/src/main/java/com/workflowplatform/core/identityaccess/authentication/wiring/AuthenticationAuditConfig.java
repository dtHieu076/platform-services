package com.workflowplatform.core.identityaccess.authentication.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.audit.AuthenticationAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuthenticationAuditConfig {

    @Bean
    public AuthenticationAuditPort authenticationAuditPort(AuditLogWriter auditLogWriter) {
        return new AuthenticationAuditAdapter(auditLogWriter);
    }
}