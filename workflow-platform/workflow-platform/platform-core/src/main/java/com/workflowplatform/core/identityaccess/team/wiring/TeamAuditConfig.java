package com.workflowplatform.core.identityaccess.team.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamAuditPort;
import com.workflowplatform.core.identityaccess.team.infrastructure.audit.TeamAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TeamAuditConfig {

    @Bean
    public TeamAuditPort teamAuditPort(AuditLogWriter auditLogWriter) {
        return new TeamAuditAdapter(auditLogWriter);
    }
}
