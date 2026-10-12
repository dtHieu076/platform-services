package com.workflowplatform.core.identityaccess.lookup.service.impl;

import com.workflowplatform.core.identityaccess.lookup.dto.response.IdentityResponse;
import com.workflowplatform.core.identityaccess.lookup.service.IdentityLookupService;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRoleRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserTeamScopeRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IdentityLookupServiceImpl implements IdentityLookupService {

  private final UserRepository users;
  private final UserRoleRepository roles;
  private final UserTeamScopeRepository teamScopes;

  @Override
  public Optional<IdentityResponse> findById(UUID id) {
    if (id == null) {
      return Optional.empty();
    }
    return users
        .findById(id)
        .map(
            user ->
                new IdentityResponse(
                    user.getId(),
                    user.getEmail(),
                    user.getDisplayName(),
                    user.isDisabled(),
                    roles.findRoleNamesByUserId(id),
                    teamScopes.findTeamIdsByUserId(id)));
  }
}
