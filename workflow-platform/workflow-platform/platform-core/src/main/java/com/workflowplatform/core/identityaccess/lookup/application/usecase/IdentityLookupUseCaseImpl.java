package com.workflowplatform.core.identityaccess.lookup.application.usecase;

import com.workflowplatform.core.identityaccess.lookup.application.port.in.IdentityLookupUseCase;
import com.workflowplatform.core.identityaccess.lookup.application.view.IdentityView;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserRoleRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserTeamScopeRepositoryPort;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;

import java.util.Optional;
import java.util.UUID;

public final class IdentityLookupUseCaseImpl implements IdentityLookupUseCase {

    private final UserAccountRepositoryPort users;
    private final UserRoleRepositoryPort roles;
    private final UserTeamScopeRepositoryPort teamScopes;

    public IdentityLookupUseCaseImpl(
            UserAccountRepositoryPort users,
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort teamScopes
    ) {
        this.users = users;
        this.roles = roles;
        this.teamScopes = teamScopes;
    }

    @Override
    public Optional<IdentityView> findById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }

        return users.findById(id).map(user -> new IdentityView(
                user.id().value(),
                user.email().value(),
                user.displayName().value(),
                user.isDisabled(),
                roles.findRoleNamesByUserId(id),
                teamScopes.findTeamIdsByUserId(id)
        ));
    }
}