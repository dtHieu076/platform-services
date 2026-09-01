package com.workflowplatform.core.processdefinition.application.port.out;

import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import java.util.Optional;
import java.util.UUID;

/**
 * Outbound Port: Giao tiếp tầng dữ liệu cho Aggregate ProcessDefinition.
 */
public interface ProcessDefinitionRepositoryPort {

    boolean existsActiveByEnvironmentAndBpmnProcessId(UUID environmentId, String bpmnProcessId);

    Optional<ProcessDefinition> findByEnvironmentAndBpmnProcessId(UUID environmentId, String bpmnProcessId);

    Optional<ProcessDefinition> findById(UUID processDefinitionId);

    Optional<ProcessDefinition> findByIdAndEnvironment(UUID processDefinitionId, UUID environmentId);

    ProcessDefinition save(ProcessDefinition definition);
}