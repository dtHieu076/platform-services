package com.workflowplatform.core.incident.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class IncidentCommentPolicy {
  public void validateContent(String content) {
    if (content == null || content.trim().isEmpty())
      throw new IllegalArgumentException("COMMENT_REQUIRED");
    if (content.length() > 2000) throw new IllegalArgumentException("COMMENT_TOO_LONG");
  }
}
