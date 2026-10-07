package com.workflowplatform.core.jobgateway.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RegisterWorkerResponse(
    String workerId,
    UUID serviceId,
    String serviceName,
    List<String> grantedTopics,
    List<RejectedTopic> rejectedTopics,
    Instant registeredAt) {

  public RegisterWorkerResponse {
    grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
    rejectedTopics = rejectedTopics == null ? List.of() : List.copyOf(rejectedTopics);
  }

  public record RejectedTopic(String topicName, String reason) {}
}
