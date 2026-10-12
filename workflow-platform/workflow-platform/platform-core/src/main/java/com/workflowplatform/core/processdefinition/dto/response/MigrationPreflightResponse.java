package com.workflowplatform.core.processdefinition.dto.response;

import java.util.List;

public record MigrationPreflightResponse(
    boolean compatible, List<String> blockers, List<String> warnings) {

  public MigrationPreflightResponse {
    blockers = blockers == null ? List.of() : List.copyOf(blockers);
    warnings = warnings == null ? List.of() : List.copyOf(warnings);
  }
}
