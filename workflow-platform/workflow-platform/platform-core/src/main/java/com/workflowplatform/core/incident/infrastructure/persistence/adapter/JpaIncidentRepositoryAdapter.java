package com.workflowplatform.core.incident.infrastructure.persistence.adapter;

import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.domain.model.Incident;
import com.workflowplatform.core.incident.infrastructure.persistence.mapper.IncidentJpaMapper;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import java.util.*;

public final class JpaIncidentRepositoryAdapter implements IncidentRepositoryPort {
    private final IncidentSpringDataRepository repo; private final IncidentJpaMapper mapper; private final ProcessInstanceLookupPort processInstances;
    public JpaIncidentRepositoryAdapter(IncidentSpringDataRepository repo, IncidentJpaMapper mapper, ProcessInstanceLookupPort processInstances){this.repo=repo;this.mapper=mapper;this.processInstances=processInstances;}
    public Optional<Incident> findById(UUID incidentId){return repo.findById(incidentId).map(mapper::toDomain);}
    public Optional<Incident> findByIdAndEnvironment(UUID incidentId, UUID environmentId){return repo.findById(incidentId).filter(e -> processInstances.belongsToEnvironment(e.getProcessInstanceId(), environmentId)).map(mapper::toDomain);}
    public Incident save(Incident incident){return mapper.toDomain(repo.save(mapper.toEntity(incident)));}
}
