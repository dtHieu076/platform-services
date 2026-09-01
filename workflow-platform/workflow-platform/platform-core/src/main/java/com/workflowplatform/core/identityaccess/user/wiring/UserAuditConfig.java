package com.workflowplatform.core.identityaccess.user.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAuditPort;
import com.workflowplatform.core.identityaccess.user.infrastructure.audit.UserAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserAuditConfig {

    @Bean
    public UserAuditPort userAuditPort(AuditLogWriter auditLogWriter) {
        return new UserAuditAdapter(auditLogWriter);
    }
}
