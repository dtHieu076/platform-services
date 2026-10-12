package com.workflowplatform.core.integration.dto.request;

import java.util.Set;

public record ReplaceServiceTopicPermissionsRequest(Set<String> topicNames, String reason) {

  public ReplaceServiceTopicPermissionsRequest {
    topicNames = topicNames == null ? Set.of() : Set.copyOf(topicNames);
  }
}
