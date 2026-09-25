package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.infrastructure.processdefinition.ProcessDefinitionServiceTopicGrantAdapter;
import com.workflowplatform.core.processdefinition.application.port.out.ServiceTopicGrantPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationProcessDefinitionConfig {

    @Bean
    public ServiceTopicGrantPort serviceTopicGrantPort(
            ServiceRepositoryPort services,
            ServiceTopicPermissionRepositoryPort permissions
    ) {
        return new ProcessDefinitionServiceTopicGrantAdapter(services, permissions);
    }
}