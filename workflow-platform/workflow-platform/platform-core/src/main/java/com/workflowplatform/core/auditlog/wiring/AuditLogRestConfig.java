package com.workflowplatform.core.auditlog.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogWritePort;
import com.workflowplatform.core.auditlog.application.port.out.CurrentAuditActorPort;
import com.workflowplatform.core.auditlog.domain.policy.AuditLogAppendOnlyPolicy;
import com.workflowplatform.core.auditlog.infrastructure.request.HttpAuditRequestMetadataAdapter;
import com.workflowplatform.core.auditlog.infrastructure.security.CurrentAuditActorAdapter;
import com.workflowplatform.core.auditlog.infrastructure.writer.AuditLogWriterImpl;
import com.workflowplatform.core.auditlog.interfaces.rest.mapper.AuditLogRestMapper;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import com.workflowplatform.core.shared.application.security.ActorContextPort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuditLogRestConfig {

    @Bean
    AuditLogRestMapper auditLogRestMapper() {
        return new AuditLogRestMapper();
    }

    @Bean
    HttpAuditRequestMetadataAdapter
            httpAuditRequestMetadataAdapter() {
        return new HttpAuditRequestMetadataAdapter();
    }

    @Bean
    CurrentAuditActorPort currentAuditActorPort(
            ActorContextPort actorContext
    ) {
        return new CurrentAuditActorAdapter(
                actorContext
        );
    }

    @Bean
    AuditLogWriter auditLogWriter(
            AuditLogWritePort writePort,
            CurrentAuditActorPort actorPort,
            HttpAuditRequestMetadataAdapter metadataAdapter,
            AuditLogAppendOnlyPolicy policy,
            ObjectMapper objectMapper,
            ClockPort auditLogClock
    ) {
        return new AuditLogWriterImpl(
                writePort,
                actorPort,
                metadataAdapter,
                policy,
                objectMapper,
                auditLogClock
        );
    }
}
