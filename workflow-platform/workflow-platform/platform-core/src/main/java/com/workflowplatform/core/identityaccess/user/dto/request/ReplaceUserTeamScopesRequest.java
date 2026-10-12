package com.workflowplatform.core.identityaccess.user.dto.request;

import java.util.Set;
import java.util.UUID;

public record ReplaceUserTeamScopesRequest(Set<UUID> teamIds) {
  public ReplaceUserTeamScopesRequest {
    teamIds = teamIds == null ? Set.of() : Set.copyOf(teamIds);
  }
}
