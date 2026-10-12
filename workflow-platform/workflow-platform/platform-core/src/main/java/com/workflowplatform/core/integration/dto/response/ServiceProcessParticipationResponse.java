package com.workflowplatform.core.integration.dto.response;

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
    List<ServiceTopicParticipationResponse> topics) {

  public ServiceProcessParticipationResponse {
    topics = topics == null ? List.of() : List.copyOf(topics);
  }
}
