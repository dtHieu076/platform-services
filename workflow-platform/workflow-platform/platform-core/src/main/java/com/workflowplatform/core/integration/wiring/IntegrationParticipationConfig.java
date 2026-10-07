package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.port.out.ServiceProcessParticipationPort;
import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import com.workflowplatform.core.processdefinition.infrastructure.integration.IntegrationServiceProcessParticipationAdapter;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionVersionSpringDataRepository;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessTopicReferenceSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationParticipationConfig {
    @Bean
    ServiceProcessParticipationPort integrationServiceProcessParticipationPort(
            ProcessDefinitionSpringDataRepository definitions,
            ProcessDefinitionVersionSpringDataRepository versions,
            ProcessTopicReferenceSpringDataRepository references,
            TeamLookupPort teams
    ) {
        return new IntegrationServiceProcessParticipationAdapter(
                definitions, versions, references, teams
        );
    }
}
