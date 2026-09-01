package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.infrastructure.integration.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessDefinitionIntegrationConfig {

    @Bean
    public TeamLookupPort teamLookupPort() {
        return new TeamLookupAdapter();
    }

    @Bean
    public TopicCatalogPort topicCatalogPort() {
        return new TopicCatalogAdapter();
    }

    @Bean
    public ServiceCatalogPort serviceCatalogPort() {
        return new ServiceCatalogAdapter();
    }

    @Bean
    public ProcessInstanceCounterPort processInstanceCounterPort() {
        return new ProcessInstanceCounterAdapter();
    }

    @Bean
    public ProcessInstanceBulkActionPort processInstanceBulkActionPort() {
        return new ProcessInstanceBulkActionAdapter();
    }

    @Bean
    public BackgroundJobPort backgroundJobPort() {
        return new BackgroundJobAdapter();
    }
}