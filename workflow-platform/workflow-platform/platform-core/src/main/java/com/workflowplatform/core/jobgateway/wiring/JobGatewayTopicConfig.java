package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.application.port.out.TopicConfigLookupPort;
import com.workflowplatform.core.jobgateway.application.port.out.TopicLookupPort;
import com.workflowplatform.core.jobgateway.infrastructure.topic.JpaTopicConfigLookupAdapter;
import com.workflowplatform.core.jobgateway.infrastructure.topic.JpaTopicLookupAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayTopicConfig {
    @Bean
    TopicLookupPort jobGatewayTopicLookupPort() {
        return new JpaTopicLookupAdapter();
    }

    @Bean
    TopicConfigLookupPort jobGatewayTopicConfigLookupPort() {
        return new JpaTopicConfigLookupAdapter();
    }
}
