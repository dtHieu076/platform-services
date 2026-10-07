package com.workflowplatform.core.integration.application.view;

import java.util.List;
import java.util.UUID;

public record ServiceProcessParticipationView(
        UUID processDefinitionId,
        String processKey,
        String processName,
        String processStatus,
        UUID ownerTeamId,
        String ownerTeamName,
        int latestVersion,
        List<ServiceTopicParticipationView> topics
) {
    public ServiceProcessParticipationView {
        topics = topics == null ? List.of() : List.copyOf(topics);
    }
}
