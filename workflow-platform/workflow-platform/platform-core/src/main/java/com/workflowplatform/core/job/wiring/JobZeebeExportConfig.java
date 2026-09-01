package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.infrastructure.zeebeexport.JobZeebeExportAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobZeebeExportConfig {
    @Bean
    ZeebeExportRecordHandler jobZeebeExportRecordHandler() {
        return new JobZeebeExportAdapter();
    }
}
