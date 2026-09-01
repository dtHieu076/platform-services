package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.domain.policy.JobQueryPolicy;
import com.workflowplatform.core.job.domain.policy.JobReadScopePolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobUseCaseConfig {
    @Bean
    JobQueryPolicy jobQueryPolicy() {
        return new JobQueryPolicy();
    }

    @Bean
    JobReadScopePolicy jobReadScopePolicy() {
        return new JobReadScopePolicy();
    }
}
