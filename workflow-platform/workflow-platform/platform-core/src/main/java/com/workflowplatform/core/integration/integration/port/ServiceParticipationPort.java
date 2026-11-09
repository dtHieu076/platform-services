package com.workflowplatform.core.integration.integration.port;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.workflowplatform.core.integration.dto.PermissionContracts.ServiceProcessReferenceResponse;

public interface ServiceParticipationPort {
    List<ServiceProcessReferenceResponse> findLatestReferences(UUID environmentId, Collection<UUID> topicIds);

    List<ServiceProcessReferenceResponse> findAllReferencesForProcesses(UUID environmentId,
            Collection<UUID> processDefinitionIds);

    List<ServiceProcessReferenceResponse> findAllLatestReferencesInEnvironment(UUID environmentId);
}