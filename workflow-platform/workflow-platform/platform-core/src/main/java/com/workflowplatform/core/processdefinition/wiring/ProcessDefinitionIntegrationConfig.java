package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.identityaccess.lookup.application.port.in.TeamLookupUseCase;
import com.workflowplatform.core.identityaccess.lookup.application.usecase.TeamLookupUseCaseImpl;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamRepositoryPort;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import com.workflowplatform.core.processdefinition.application.port.out.BackgroundJobPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessInstanceBulkActionPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessInstanceCounterPort;
import com.workflowplatform.core.processdefinition.application.port.out.ServiceCatalogPort;
import com.workflowplatform.core.processdefinition.application.port.out.TeamLookupPort;
import com.workflowplatform.core.processdefinition.application.port.out.TopicCatalogPort;
import com.workflowplatform.core.processdefinition.infrastructure.integration.BackgroundJobAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.integration.ProcessInstanceBulkActionAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.integration.ProcessInstanceCounterAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.integration.ServiceCatalogAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.integration.TeamLookupAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.integration.TopicCatalogAdapter;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessTopicPort;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessTopicReferenceSpringDataRepository;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.infrastructure.processdefinition.ProcessDefinitionTopicAdapter;

@Configuration
public class ProcessDefinitionIntegrationConfig {

    @Bean
    public TopicCatalogPort topicCatalogPort() {
        return new TopicCatalogAdapter();
    }

    @Bean
    public ServiceCatalogPort serviceCatalogPort() {
        return new ServiceCatalogAdapter();
    }

    @Bean
    public TeamLookupUseCase teamLookupUseCase(
            TeamRepositoryPort teamRepository
    ) {
        return new TeamLookupUseCaseImpl(teamRepository);
    }

    @Bean
    public TeamLookupPort teamLookupPort(
            TeamLookupUseCase teamLookup
    ) {
        return new TeamLookupAdapter(teamLookup);
    }

    @Bean
    public ProcessInstanceCounterPort processInstanceCounterPort(
            ProcessInstanceSpringDataRepository processInstances,
            IncidentSpringDataRepository incidents
    ) {
        return new ProcessInstanceCounterAdapter(
                processInstances,
                incidents
        );
    }

    @Bean
    public ProcessInstanceBulkActionPort processInstanceBulkActionPort() {
        return new ProcessInstanceBulkActionAdapter();
    }

    @Bean
    public BackgroundJobPort backgroundJobPort() {
        return new BackgroundJobAdapter();
    }

    @Bean
public ProcessTopicPort processTopicPort(
        TopicRepositoryPort topics,
        ProcessTopicReferenceSpringDataRepository references
) {
    return new ProcessDefinitionTopicAdapter(
            topics,
            references
    );
}
}