package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessInstanceCounterPort;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;

import java.util.Objects;
import java.util.UUID;

public final class ProcessInstanceCounterAdapter
        implements ProcessInstanceCounterPort {

    private static final String RUNNING_STATUS = "running";
    private static final String OPEN_STATUS = "open";

    private final ProcessInstanceSpringDataRepository processInstances;
    private final IncidentSpringDataRepository incidents;

    public ProcessInstanceCounterAdapter(
            ProcessInstanceSpringDataRepository processInstances,
            IncidentSpringDataRepository incidents
    ) {
        this.processInstances = Objects.requireNonNull(
                processInstances,
                "processInstances"
        );
        this.incidents = Objects.requireNonNull(
                incidents,
                "incidents"
        );
    }

    @Override
    public long countRunningByDefinitionId(
            UUID processDefinitionId
    ) {
        Objects.requireNonNull(
                processDefinitionId,
                "processDefinitionId"
        );

        return processInstances
                .countByProcessDefinitionIdAndStatus(
                        processDefinitionId,
                        RUNNING_STATUS
                );
    }

    @Override
    public long countOpenIncidentsByDefinitionId(
            UUID processDefinitionId
    ) {
        Objects.requireNonNull(
                processDefinitionId,
                "processDefinitionId"
        );

        return incidents
                .countByProcessDefinitionIdAndStatus(
                        processDefinitionId,
                        OPEN_STATUS
                );
    }
}
