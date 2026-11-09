package com.workflowplatform.core.incident.integration.port;

import com.workflowplatform.core.incident.dto.IncidentContracts.RelatedJobResponse;
import java.util.UUID;

public interface IncidentLookupPort {

    String identityDisplayName(UUID actorId);

    String processName(UUID processDefinitionId);

    boolean processInstanceBelongsToEnvironment(UUID processInstanceId, UUID environmentId);

    String topicName(UUID topicId);

    RelatedJobResponse relatedJobByZeebeKey(Long zeebeJobKey);
}