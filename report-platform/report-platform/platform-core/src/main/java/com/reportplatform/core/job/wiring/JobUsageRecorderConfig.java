package com.reportplatform.core.job.wiring;

import com.reportplatform.core.job.application.port.out.FieldUsageRecorderPort;
import com.reportplatform.core.job.infrastructure.usage.AfterCommitFieldUsageRecorderAdapter;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * US-044 #2: bean FieldUsageRecorderPort (adapter afterCommit + REQUIRES_NEW).
 * Tách config riêng để không đụng JobAdapterConfig sẵn có.
 */
@Configuration
class JobUsageRecorderConfig {
    @Bean
    FieldUsageRecorderPort fieldUsageRecorderPort(ReportDefinitionReadModel readModel,
                                                  JdbcTemplate jdbc,
                                                  PlatformTransactionManager txManager) {
        return new AfterCommitFieldUsageRecorderAdapter(readModel, jdbc, txManager);
    }
}
