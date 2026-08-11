package com.reportplatform.core.auditlog.wiring;

import com.reportplatform.core.auditlog.application.port.in.RecordAuditUseCase;
import com.reportplatform.core.auditlog.application.port.out.CurrentActorProvider;
import com.reportplatform.core.auditlog.infrastructure.messaging.AuditRecordingListener;
import com.reportplatform.core.auditlog.infrastructure.security.SecurityContextActorProvider;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * §10 — Wiring cầu nối audit event-driven. Chỉ @Bean factory, không logic.
 */
@Configuration
class AuditLogListenerConfig {

    @Bean
    CurrentActorProvider currentActorProvider() {
        return new SecurityContextActorProvider();
    }

    @Bean
    AuditRecordingListener auditRecordingListener(RecordAuditUseCase recordAuditUseCase,
                                                  CurrentActorProvider currentActorProvider) {
        return new AuditRecordingListener(recordAuditUseCase, currentActorProvider);
    }
}