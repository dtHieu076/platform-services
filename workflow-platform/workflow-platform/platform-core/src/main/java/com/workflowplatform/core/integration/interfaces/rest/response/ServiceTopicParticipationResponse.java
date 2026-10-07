package com.workflowplatform.core.integration.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ServiceTopicParticipationResponse(
        UUID permissionId,
        UUID topicId,
        String topicName,
        List<ServiceTaskReferenceResponse> serviceTasks,
        Instant grantedAt,
        UUID grantedBy,
        Long onlineWorkerCount
) {}
