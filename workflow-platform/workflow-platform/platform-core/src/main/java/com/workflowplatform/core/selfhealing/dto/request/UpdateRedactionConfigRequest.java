package com.workflowplatform.core.selfhealing.dto.request;

import java.util.List;

public record UpdateRedactionConfigRequest(Boolean enabled, List<RedactionRuleDto> rules) {
  public record RedactionRuleDto(String id, String variablePattern, String scope) {}
}
