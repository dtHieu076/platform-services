package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.interfaces.rest.mapper.JobGatewayRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayRestConfig {
    @Bean
    JobGatewayRestMapper jobGatewayRestMapper() {
        return new JobGatewayRestMapper();
    }
}
