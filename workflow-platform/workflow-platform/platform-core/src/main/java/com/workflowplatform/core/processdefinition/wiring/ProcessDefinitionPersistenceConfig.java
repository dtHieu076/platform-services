package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.adapter.*;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.mapper.*;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ProcessDefinitionPersistenceConfig {

    @Bean
    public ProcessDefinitionJpaMapper processDefinitionJpaMapper() {
        return new ProcessDefinitionJpaMapper();
    }

    @Bean
    public ProcessDefinitionVersionJpaMapper processDefinitionVersionJpaMapper() {
        return new ProcessDefinitionVersionJpaMapper();
    }

    @Bean
    public ProcessTagJpaMapper processTagJpaMapper() {
        return new ProcessTagJpaMapper();
    }

    @Bean
    public TagMasterJpaMapper tagMasterJpaMapper() {
        return new TagMasterJpaMapper();
    }

    @Bean
    public ProcessDefinitionRepositoryPort processDefinitionRepositoryPort(
            ProcessDefinitionSpringDataRepository repo,
            ProcessDefinitionJpaMapper mapper) {
        return new JpaProcessDefinitionRepositoryAdapter(repo, mapper);
    }

    @Bean
    public ProcessDefinitionVersionRepositoryPort processDefinitionVersionRepositoryPort(
            ProcessDefinitionVersionSpringDataRepository repo,
            ProcessDefinitionVersionJpaMapper mapper) {
        return new JpaProcessDefinitionVersionRepositoryAdapter(repo, mapper);
    }

    @Bean
    public ProcessTagRepositoryPort processTagRepositoryPort(
            ProcessTagSpringDataRepository processTags,
            TagMasterSpringDataRepository tagMasters,
            Clock clock) {
        return new JpaProcessTagRepositoryAdapter(processTags, tagMasters, clock);
    }

    @Bean
    public TagMasterRepositoryPort tagMasterRepositoryPort(
            TagMasterSpringDataRepository repo,
            Clock clock) {
        return new JpaTagMasterRepositoryAdapter(repo, clock);
    }

    @Bean
    public ProcessDefinitionQueryPort processDefinitionQueryPort(
            ProcessDefinitionSpringDataRepository definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            TeamLookupPort teams) {
        return new JpaProcessDefinitionQueryAdapter(definitions, versions, tags, counters, teams);
    }
}