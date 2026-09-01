package com.workflowplatform.core.topic.wiring;

import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.topic.application.port.out.TopicEnvironmentPort;
import com.workflowplatform.core.topic.infrastructure.environment.SystemConfigTopicEnvironmentAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TopicEnvironmentConfig {
    @Bean TopicEnvironmentPort topicEnvironmentPort(EnvironmentResolver resolver) { return new SystemConfigTopicEnvironmentAdapter(resolver); }
}
