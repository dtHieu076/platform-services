package com.workflowplatform.core.auditlog.wiring;

import com.workflowplatform.core.auditlog.application.port.out.AuditLogWritePort;
import com.workflowplatform.core.auditlog.infrastructure.persistence.adapter.JpaAuditLogWriteAdapter;
import com.workflowplatform.core.auditlog.infrastructure.persistence.mapper.AuditLogJpaMapper;
import com.workflowplatform.core.auditlog.infrastructure.persistence.repository.AuditLogSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuditLogPersistenceConfig {

    @Bean
    public AuditLogJpaMapper auditLogJpaMapper() {
        return new AuditLogJpaMapper();
    }

    @Bean
    public AuditLogWritePort auditLogWritePort(
            AuditLogSpringDataRepository repository,
            AuditLogJpaMapper mapper) {
        return new JpaAuditLogWriteAdapter(repository, mapper);
    }
}