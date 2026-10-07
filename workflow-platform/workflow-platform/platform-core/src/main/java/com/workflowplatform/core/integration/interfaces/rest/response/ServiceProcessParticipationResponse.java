package com.workflowplatform.core.integration.interfaces.rest.response;

import java.util.List;
import java.util.UUID;

public record ServiceProcessParticipationResponse(
        UUID processDefinitionId,
        String processKey,
        String processName,
        String processStatus,
        UUID ownerTeamId,
        String ownerTeamName,
        int latestVersion,
        List<ServiceTopicParticipationResponse> topics
) {}
