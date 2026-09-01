package com.workflowplatform.core.processdefinition.infrastructure.persistence.adapter;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionVersionRepositoryPort;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinitionVersion;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.mapper.ProcessDefinitionVersionJpaMapper;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionVersionSpringDataRepository;
import java.util.*;

public final class JpaProcessDefinitionVersionRepositoryAdapter implements ProcessDefinitionVersionRepositoryPort {
    private final ProcessDefinitionVersionSpringDataRepository repo; private final ProcessDefinitionVersionJpaMapper mapper;
    public JpaProcessDefinitionVersionRepositoryAdapter(ProcessDefinitionVersionSpringDataRepository repo, ProcessDefinitionVersionJpaMapper mapper) { this.repo=repo; this.mapper=mapper; }
    public Optional<ProcessDefinitionVersion> findByDefinitionIdAndVersion(UUID processDefinitionId, int versionNumber) { return repo.findByProcessDefinitionIdAndVersionNumber(processDefinitionId, versionNumber).map(mapper::toDomain); }
    public List<ProcessDefinitionVersion> findByDefinitionId(UUID processDefinitionId) { return repo.findByProcessDefinitionIdOrderByVersionNumberDesc(processDefinitionId).stream().map(mapper::toDomain).toList(); }
    public ProcessDefinitionVersion save(ProcessDefinitionVersion version) { return mapper.toDomain(repo.save(mapper.toEntity(version))); }
}
