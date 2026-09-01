package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.application.port.out.JobEnvironmentPort;
import com.workflowplatform.core.job.infrastructure.environment.SystemConfigJobEnvironmentAdapter;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobEnvironmentConfig {
    @Bean
    JobEnvironmentPort jobEnvironmentPort(EnvironmentResolver resolver) {
        return new SystemConfigJobEnvironmentAdapter(resolver);
    }
}
