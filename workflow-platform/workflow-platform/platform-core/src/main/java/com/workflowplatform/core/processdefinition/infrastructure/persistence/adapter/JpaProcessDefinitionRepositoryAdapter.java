package com.workflowplatform.core.processdefinition.infrastructure.persistence.adapter;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionRepositoryPort;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.mapper.ProcessDefinitionJpaMapper;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;

import java.util.Optional;
import java.util.UUID;

public final class JpaProcessDefinitionRepositoryAdapter implements ProcessDefinitionRepositoryPort {

    private final ProcessDefinitionSpringDataRepository repo;
    private final ProcessDefinitionJpaMapper mapper;

    public JpaProcessDefinitionRepositoryAdapter(
            ProcessDefinitionSpringDataRepository repo,
            ProcessDefinitionJpaMapper mapper
    ) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @Override
    public boolean existsActiveByEnvironmentAndBpmnProcessId(UUID environmentId, String bpmnProcessId) {
        return repo.existsByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, bpmnProcessId);
    }

    @Override
    public Optional<ProcessDefinition> findByEnvironmentAndBpmnProcessId(UUID environmentId, String bpmnProcessId) {
        return repo.findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, bpmnProcessId)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<ProcessDefinition> findById(UUID processDefinitionId) {
        return repo.findById(processDefinitionId)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<ProcessDefinition> findByIdAndEnvironment(UUID processDefinitionId, UUID environmentId) {
        return repo.findByIdAndEnvironmentId(processDefinitionId, environmentId)
                .map(mapper::toDomain);
    }

    @Override
    public ProcessDefinition save(ProcessDefinition definition) {
        return mapper.toDomain(repo.save(mapper.toEntity(definition)));
    }
}