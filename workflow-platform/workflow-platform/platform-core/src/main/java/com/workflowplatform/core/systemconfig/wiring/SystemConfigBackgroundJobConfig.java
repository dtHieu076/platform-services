package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigBackgroundJobPort;
import com.workflowplatform.core.systemconfig.infrastructure.backgroundjob.SystemConfigBackgroundJobAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigBackgroundJobConfig {
    @Bean SystemConfigBackgroundJobPort systemConfigBackgroundJobPort() { return new SystemConfigBackgroundJobAdapter(); }
}
