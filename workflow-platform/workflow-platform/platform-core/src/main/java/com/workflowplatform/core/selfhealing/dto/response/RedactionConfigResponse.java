package com.workflowplatform.core.selfhealing.dto.response;

import java.util.List;

public record RedactionConfigResponse(boolean enabled, List<RedactionRuleDto> rules) {
  public RedactionConfigResponse {
    rules = rules == null ? List.of() : List.copyOf(rules);
  }

  public record RedactionRuleDto(String id, String variablePattern, String scope) {}
}
