package com.workflowplatform.core.integration.application.view;

import java.util.UUID;

public record ServiceProcessReferenceView(
        UUID processDefinitionId,
        String processKey,
        String processName,
        String processStatus,
        UUID ownerTeamId,
        String ownerTeamName,
        int latestVersion,
        UUID topicId,
        String elementId,
        String elementName
) {}
