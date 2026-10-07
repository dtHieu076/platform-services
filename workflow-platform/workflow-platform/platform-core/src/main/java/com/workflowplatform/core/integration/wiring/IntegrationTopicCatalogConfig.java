package com.workflowplatform.core.integration.wiring;
import com.workflowplatform.core.integration.application.port.out.IntegrationTopicCatalogPort;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.infrastructure.integration.IntegrationTopicCatalogAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
public class IntegrationTopicCatalogConfig {
    @Bean IntegrationTopicCatalogPort integrationTopicCatalogPort(TopicRepositoryPort topics) { return new IntegrationTopicCatalogAdapter(topics); }
}
