package com.reportplatform.core.job.wiring;

import com.reportplatform.core.job.application.port.out.JobUsageReadModel;
import com.reportplatform.core.job.infrastructure.readmodel.JobUsageReadModelAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/** US-044: expose JobUsageReadModel (đọc report_job) cho reportdefinition qua port công khai. */
@Configuration
class JobUsageConfig {
    @Bean
    JobUsageReadModel jobUsageReadModel(JdbcTemplate jdbc) {
        return new JobUsageReadModelAdapter(jdbc);
    }
}
