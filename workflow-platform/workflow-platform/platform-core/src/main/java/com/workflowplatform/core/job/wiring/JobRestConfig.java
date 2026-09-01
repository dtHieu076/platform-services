package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.interfaces.rest.mapper.JobRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobRestConfig {
    @Bean
    JobRestMapper jobRestMapper() {
        return new JobRestMapper();
    }
}
