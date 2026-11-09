package com.workflowplatform.core.identityaccess.lookup;

import com.workflowplatform.core.identityaccess.lookup.LookupContracts.IdentityResponse;
import com.workflowplatform.core.identityaccess.lookup.LookupContracts.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.team.repository.TeamRepository;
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
public class LookupServiceImpl implements LookupService {

    private final UserRepository users;
    private final UserRoleRepository roles;
    private final UserTeamScopeRepository teamScopes;
    private final TeamRepository teams;

    @Override
    public Optional<IdentityResponse> findIdentityById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return users
                .findById(id)
                .map(
                        user -> new IdentityResponse(
                                user.getId(),
                                user.getEmail(),
                                user.getDisplayName(),
                                user.isDisabled(),
                                roles.findRoleNamesByUserId(id),
                                teamScopes.findTeamIdsByUserId(id)));
    }

    @Override
    public Optional<TeamLookupResponse> findTeamById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return teams
                .findById(id)
                .map(team -> new TeamLookupResponse(team.getId(), team.getName(), team.getDisplayName()));
    }
}