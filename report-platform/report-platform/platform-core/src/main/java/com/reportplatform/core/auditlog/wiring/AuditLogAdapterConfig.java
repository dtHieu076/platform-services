package com.reportplatform.core.auditlog.wiring;

import com.reportplatform.core.auditlog.application.port.out.AuditLogReadModel;
import com.reportplatform.core.auditlog.application.port.out.AuditLogRepository;
import com.reportplatform.core.auditlog.infrastructure.persistence.repository.AuditLogRepositoryAdapter;
import com.reportplatform.core.auditlog.infrastructure.persistence.repository.AuditLogSpringDataRepository;
import com.reportplatform.core.auditlog.infrastructure.readmodel.AuditLogReadModelAdapter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class AuditLogAdapterConfig {

    @Bean
    AuditLogRepository auditLogRepository(AuditLogSpringDataRepository sd) {
        return new AuditLogRepositoryAdapter(sd);
    }

    @Bean
    AuditLogReadModel auditLogReadModel(JdbcTemplate jdbc) {
        return new AuditLogReadModelAdapter(jdbc);
    }
}
