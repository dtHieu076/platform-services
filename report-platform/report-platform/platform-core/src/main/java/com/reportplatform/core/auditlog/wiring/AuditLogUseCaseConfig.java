package com.reportplatform.core.auditlog.wiring;

import com.reportplatform.core.auditlog.application.port.in.GetAuditLogUseCase;
import com.reportplatform.core.auditlog.application.port.in.RecordAuditUseCase;
import com.reportplatform.core.auditlog.application.port.in.SearchAuditLogsUseCase;
import com.reportplatform.core.auditlog.application.port.out.AuditLogReadModel;
import com.reportplatform.core.auditlog.application.port.out.AuditLogRepository;
import com.reportplatform.core.auditlog.application.usecase.GetAuditLogUseCaseImpl;
import com.reportplatform.core.auditlog.application.usecase.RecordAuditUseCaseImpl;
import com.reportplatform.core.auditlog.application.usecase.SearchAuditLogsUseCaseImpl;
import com.reportplatform.core.auditlog.infrastructure.transaction.TransactionalRecordAuditUseCase;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AuditLogUseCaseConfig {

    @Bean
    RecordAuditUseCase recordAuditUseCase(AuditLogRepository repo) {
        return new TransactionalRecordAuditUseCase(new RecordAuditUseCaseImpl(repo));
    }

    @Bean
    GetAuditLogUseCase getAuditLogUseCase(AuditLogReadModel rm) {
        return new GetAuditLogUseCaseImpl(rm);
    }

    @Bean
    SearchAuditLogsUseCase searchAuditLogsUseCase(AuditLogReadModel rm) {
        return new SearchAuditLogsUseCaseImpl(rm);
    }
}
