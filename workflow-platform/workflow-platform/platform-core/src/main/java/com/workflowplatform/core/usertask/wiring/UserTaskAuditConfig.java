package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.usertask.application.port.out.UserTaskAuditPort;
import com.workflowplatform.core.usertask.infrastructure.audit.UserTaskAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskAuditConfig {
    @Bean UserTaskAuditPort userTaskAuditPort(AuditLogWriter writer) { return new UserTaskAuditAdapter(writer); }
}
