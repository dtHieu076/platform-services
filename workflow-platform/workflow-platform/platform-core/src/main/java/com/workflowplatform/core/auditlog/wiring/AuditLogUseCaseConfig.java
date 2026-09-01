package com.workflowplatform.core.auditlog.wiring;

import com.workflowplatform.core.auditlog.application.port.in.ExportAuditLogsUseCase;
import com.workflowplatform.core.auditlog.application.port.in.GetAuditLogDetailUseCase;
import com.workflowplatform.core.auditlog.application.port.in.ListAuditLogsUseCase;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogQueryPort;
import com.workflowplatform.core.auditlog.application.usecase.ExportAuditLogsHandler;
import com.workflowplatform.core.auditlog.application.usecase.GetAuditLogDetailHandler;
import com.workflowplatform.core.auditlog.application.usecase.ListAuditLogsHandler;
import com.workflowplatform.core.auditlog.domain.policy.AuditLogAppendOnlyPolicy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuditLogUseCaseConfig {

    @Bean
    @ConditionalOnMissingBean(AuditLogAppendOnlyPolicy.class)
    public AuditLogAppendOnlyPolicy auditLogAppendOnlyPolicy() {
        return new AuditLogAppendOnlyPolicy();
    }

    @Bean
    @ConditionalOnMissingBean(ListAuditLogsUseCase.class)
    public ListAuditLogsUseCase listAuditLogsUseCase(AuditLogQueryPort queryPort) {
        return new ListAuditLogsHandler(queryPort);
    }

    @Bean
    @ConditionalOnMissingBean(GetAuditLogDetailUseCase.class)
    public GetAuditLogDetailUseCase getAuditLogDetailUseCase(AuditLogQueryPort queryPort) {
        return new GetAuditLogDetailHandler(queryPort);
    }

    @Bean
    @ConditionalOnMissingBean(ExportAuditLogsUseCase.class)
    public ExportAuditLogsUseCase exportAuditLogsUseCase(AuditLogQueryPort queryPort) {
        return new ExportAuditLogsHandler(queryPort);
    }
}