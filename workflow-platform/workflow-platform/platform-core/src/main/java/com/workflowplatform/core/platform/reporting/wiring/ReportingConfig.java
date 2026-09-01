package com.workflowplatform.core.platform.reporting.wiring;

import com.workflowplatform.core.platform.reporting.adapter.CsvReportFileGenerator;
import com.workflowplatform.core.platform.reporting.api.ReportFileGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReportingConfig {
    @Bean
    @ConditionalOnMissingBean(ReportFileGenerator.class)
    ReportFileGenerator reportFileGenerator() {
        return new CsvReportFileGenerator();
    }
}
