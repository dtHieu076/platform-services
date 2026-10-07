package com.workflowplatform.core.integration.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ServiceTopicParticipationView(
        UUID permissionId,
        UUID topicId,
        String topicName,
        List<ServiceTaskReferenceView> serviceTasks,
        Instant grantedAt,
        UUID grantedBy,
        Long onlineWorkerCount
) {
    public ServiceTopicParticipationView {
        serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
    }
}
