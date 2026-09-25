package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.mapper.*;
import com.workflowplatform.core.processdefinition.application.port.in.*;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.usecase.*;
import com.workflowplatform.core.processdefinition.domain.policy.*;
import com.workflowplatform.core.processdefinition.infrastructure.transaction.*;
import com.workflowplatform.core.processdefinition.interfaces.rest.mapper.*;
import org.springframework.context.annotation.*;

import java.time.Clock;

@Configuration
public class ProcessDefinitionTransactionConfig {

    @Bean
public DeployProcessDefinitionUseCase
        deployProcessDefinitionUseCase(
        ProcessDefinitionRepositoryPort definitions,
        ProcessDefinitionVersionRepositoryPort versions,
        BpmnParserPort parser,
        BpmnValidatorPort validator,
        BpmnHashPort hash,
        ProcessDefinitionDeploymentPort deployment,
        ProcessTopicPort processTopics,
        ServiceTopicGrantPort topicGrants,
        ProcessDefinitionAuditPort audit,
        ProcessDeploymentPolicy policy,
        ProcessDefinitionViewMapper mapper,
        ProcessDefinitionVersionViewMapper versionMapper,
        TeamLookupPort teams,
        Clock clock
) {
    return new TransactionalDeployProcessDefinitionUseCase(
            new DeployProcessDefinitionHandler(
                    definitions,
                    versions,
                    parser,
                    validator,
                    hash,
                    deployment,
                    processTopics,
                    topicGrants,
                    audit,
                    policy,
                    mapper,
                    versionMapper,
                    teams,
                    clock
            )
    );
}

    @Bean
    public ListProcessDefinitionsUseCase listProcessDefinitionsUseCase(ProcessDefinitionQueryPort queryPort) {
        return new ListProcessDefinitionsHandler(queryPort);
    }

    @Bean
    public GetProcessDefinitionByIdUseCase getProcessDefinitionByIdUseCase(ProcessDefinitionQueryPort queryPort) {
        return new GetProcessDefinitionByIdHandler(queryPort);
    }

    @Bean
    public GetProcessDefinitionVersionUseCase getProcessDefinitionVersionUseCase(ProcessDefinitionQueryPort queryPort) {
        return new GetProcessDefinitionVersionHandler(queryPort);
    }

    @Bean
    LookupProcessDefinitionsUseCase lookupProcessDefinitionsUseCase(ProcessDefinitionQueryPort q) {
        return new LookupProcessDefinitionsHandler(q);
    }

    @Bean
    public SuspendProcessDefinitionUseCase suspendProcessDefinitionUseCase(
            ProcessDefinitionRepositoryPort definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            ProcessInstanceBulkActionPort bulkActions,
            ProcessDefinitionAuditPort audit,
            ProcessSuspendPolicy policy,
            ProcessDefinitionViewMapper mapper,
            ProcessDefinitionVersionViewMapper versionMapper,
            TeamLookupPort teams,
            Clock clock) {
        return new TransactionalSuspendProcessDefinitionUseCase(
                new SuspendProcessDefinitionHandler(
                        definitions, versions, tags, counters, bulkActions,
                        audit, policy, mapper, versionMapper, teams, clock));
    }

    @Bean
    public ActivateProcessDefinitionUseCase activateProcessDefinitionUseCase(
            ProcessDefinitionRepositoryPort definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            ProcessDefinitionAuditPort audit,
            ProcessActivatePolicy policy,
            ProcessDefinitionViewMapper mapper,
            ProcessDefinitionVersionViewMapper versionMapper,
            TeamLookupPort teams,
            Clock clock) {
        return new TransactionalActivateProcessDefinitionUseCase(
                new ActivateProcessDefinitionHandler(
                        definitions, versions, tags, counters,
                        audit, policy, mapper, versionMapper, teams, clock));
    }

    @Bean
    public ArchiveProcessDefinitionUseCase archiveProcessDefinitionUseCase(
            ProcessDefinitionRepositoryPort definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            ProcessInstanceBulkActionPort bulkActions,
            ProcessDefinitionAuditPort audit,
            ProcessArchivePolicy policy,
            ProcessDefinitionViewMapper mapper,
            ProcessDefinitionVersionViewMapper versionMapper,
            TeamLookupPort teams,
            Clock clock) {
        return new TransactionalArchiveProcessDefinitionUseCase(
                new ArchiveProcessDefinitionHandler(
                        definitions, versions, tags, counters, bulkActions,
                        audit, policy, mapper, versionMapper, teams, clock));
    }

    @Bean
    public UnarchiveProcessDefinitionUseCase unarchiveProcessDefinitionUseCase(
            ProcessDefinitionRepositoryPort definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            ProcessInstanceCounterPort counters,
            ProcessDefinitionAuditPort audit,
            ProcessUnarchivePolicy policy,
            ProcessDefinitionViewMapper mapper,
            ProcessDefinitionVersionViewMapper versionMapper,
            TeamLookupPort teams,
            Clock clock) {
        return new TransactionalUnarchiveProcessDefinitionUseCase(
                new UnarchiveProcessDefinitionHandler(
                        definitions, versions, tags, counters,
                        audit, policy, mapper, versionMapper, teams, clock));
    }

    @Bean
    ChangeProcessOwnerUseCase changeProcessOwnerUseCase(
            ProcessDefinitionRepositoryPort d,
            TeamLookupPort t,
            ProcessDefinitionAuditPort a,
            ProcessOwnerPolicy p,
            ProcessDefinitionViewMapper m,
            Clock c) {
        return new TransactionalChangeProcessOwnerUseCase(
                new ChangeProcessOwnerHandler(d, t, a, p, m, c));
    }

    @Bean
    UpdateProcessMetadataUseCase updateProcessMetadataUseCase(
            ProcessDefinitionRepositoryPort d,
            ProcessTagRepositoryPort t,
            ProcessDefinitionAuditPort a,
            ProcessMetadataPolicy p,
            ProcessDefinitionViewMapper m,
            Clock c) {
        return new TransactionalUpdateProcessMetadataUseCase(
                new UpdateProcessMetadataHandler(d, t, a, p, m, c));
    }

    @Bean
    ValidateBpmnUseCase validateBpmnUseCase(
            BpmnValidatorPort validator,
            BpmnParserPort parser,
            ProcessDefinitionAuditPort audit,
            BpmnValidationPolicy policy
    ) {
        return new TransactionalValidateBpmnUseCase(
                new ValidateBpmnHandler(validator, parser, audit, policy)
        );
    }

    @Bean
    DiffProcessDefinitionVersionsUseCase diffProcessDefinitionVersionsUseCase(
            ProcessDefinitionVersionRepositoryPort v,
            BpmnDiffPort d,
            BpmnDiffPolicy p) {
        return new DiffProcessDefinitionVersionsHandler(v, d, p);
    }

    @Bean
    ListReferencedTopicsUseCase listReferencedTopicsUseCase(TopicCatalogPort t) {
        return new ListReferencedTopicsHandler(t);
    }

    @Bean
    ListTagsMasterUseCase listTagsMasterUseCase(TagMasterRepositoryPort t) {
        return new ListTagsMasterHandler(t);
    }

    @Bean
    MigrateProcessDefinitionUseCase migrateProcessDefinitionUseCase(
            BackgroundJobPort b,
            ProcessDefinitionAuditPort a,
            ProcessMigrationPolicy p) {
        return new TransactionalMigrateProcessDefinitionUseCase(
                new MigrateProcessDefinitionHandler(b, a, p));
    }

    @Bean
    MigratePreflightUseCase migratePreflightUseCase() {
        return new MigratePreflightHandler();
    }

    @Bean
    public ProcessDefinitionRestMapper processDefinitionRestMapper() {
        return new ProcessDefinitionRestMapper();
    }

    @Bean
    ProcessDefinitionVersionRestMapper processDefinitionVersionRestMapper() {
        return new ProcessDefinitionVersionRestMapper();
    }

    @Bean
    public BpmnValidationRestMapper bpmnValidationRestMapper() {
        return new BpmnValidationRestMapper();
    }

    @Bean
    BpmnDiffRestMapper bpmnDiffRestMapper() {
        return new BpmnDiffRestMapper();
    }

    @Bean
    MigrationRestMapper migrationRestMapper() {
        return new MigrationRestMapper();
    }

    @Bean
    TagRestMapper tagRestMapper() {
        return new TagRestMapper();
    }
}