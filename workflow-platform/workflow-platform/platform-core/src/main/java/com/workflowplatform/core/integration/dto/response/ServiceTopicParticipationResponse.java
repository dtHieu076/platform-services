package com.workflowplatform.core.integration.dto.response;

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
    Long onlineWorkerCount) {

  public ServiceTopicParticipationResponse {
    serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
  }
}
