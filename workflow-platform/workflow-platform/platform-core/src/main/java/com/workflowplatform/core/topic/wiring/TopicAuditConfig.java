package com.workflowplatform.core.topic.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.topic.application.port.out.TopicAuditPort;
import com.workflowplatform.core.topic.infrastructure.audit.TopicAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TopicAuditConfig {
    @Bean TopicAuditPort topicAuditPort(AuditLogWriter auditLogWriter) { return new TopicAuditAdapter(auditLogWriter); }
}
