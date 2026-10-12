package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.lookup.dto.response.IdentityResponse;
import com.workflowplatform.core.identityaccess.lookup.service.IdentityLookupService;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserAuthorizationAdapter implements AuthenticationAuthorizationPort {

  private final IdentityLookupService lookup;

  @Override
  public Set<String> rolesOf(UUID userId) {
    return lookup.findById(userId).map(IdentityResponse::roles).orElse(Set.of());
  }

  @Override
  public Set<UUID> teamIdsOf(UUID userId) {
    return lookup.findById(userId).map(IdentityResponse::teamScopeIds).orElse(Set.of());
  }
}
