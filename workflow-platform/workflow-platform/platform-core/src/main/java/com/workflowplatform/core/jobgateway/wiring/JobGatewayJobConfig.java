package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.application.port.out.JobRecordPort;
import com.workflowplatform.core.jobgateway.infrastructure.job.JpaJobRecordAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayJobConfig {
    @Bean
    JobRecordPort jobGatewayJobRecordPort() {
        return new JpaJobRecordAdapter();
    }
}
