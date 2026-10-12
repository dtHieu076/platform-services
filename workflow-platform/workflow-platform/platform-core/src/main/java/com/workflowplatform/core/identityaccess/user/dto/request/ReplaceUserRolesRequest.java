package com.workflowplatform.core.identityaccess.user.dto.request;

import java.util.Set;

public record ReplaceUserRolesRequest(Set<String> roles) {
  public ReplaceUserRolesRequest {
    roles = roles == null ? Set.of() : Set.copyOf(roles);
  }
}
