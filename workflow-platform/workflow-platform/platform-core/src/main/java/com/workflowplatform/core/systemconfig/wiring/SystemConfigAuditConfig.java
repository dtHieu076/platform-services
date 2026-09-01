package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigAuditPort;
import com.workflowplatform.core.systemconfig.infrastructure.audit.SystemConfigAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigAuditConfig {
    @Bean SystemConfigAuditPort systemConfigAuditPort(AuditLogWriter auditLogWriter) { return new SystemConfigAuditAdapter(auditLogWriter); }
}
