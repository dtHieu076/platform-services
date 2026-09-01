package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.application.port.out.JobProcessOwnershipPort;
import com.workflowplatform.core.job.infrastructure.ownership.ProcessDefinitionJobOwnershipAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobOwnershipConfig {
    @Bean
    JobProcessOwnershipPort jobProcessOwnershipPort() {
        return new ProcessDefinitionJobOwnershipAdapter();
    }
}
