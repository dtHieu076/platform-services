package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.CreateUserCommand;
import com.workflowplatform.core.identityaccess.user.application.mapper.UserViewMapper;
import com.workflowplatform.core.identityaccess.user.application.port.in.CreateUserUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.*;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserCreationPolicy;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.RoleName;
import java.time.Clock;
import java.util.*;
import java.util.stream.Collectors;

public final class CreateUserHandler implements CreateUserUseCase {
    private final UserAccountRepositoryPort accounts; private final UserRoleRepositoryPort roles; private final UserTeamScopeRepositoryPort scopes; private final RoleCatalogPort roleCatalog; private final TeamCatalogPort teamCatalog; private final PasswordHashPort passwordHash; private final CurrentUserPort currentUser; private final UserAuditPort audit; private final UserInvitationPort invitation; private final UserCreationPolicy policy; private final UserViewMapper mapper; private final Clock clock;
    public CreateUserHandler(UserAccountRepositoryPort accounts, UserRoleRepositoryPort roles, UserTeamScopeRepositoryPort scopes, RoleCatalogPort roleCatalog, TeamCatalogPort teamCatalog, PasswordHashPort passwordHash, CurrentUserPort currentUser, UserAuditPort audit, UserInvitationPort invitation, UserCreationPolicy policy, UserViewMapper mapper, Clock clock) { this.accounts=accounts; this.roles=roles; this.scopes=scopes; this.roleCatalog=roleCatalog; this.teamCatalog=teamCatalog; this.passwordHash=passwordHash; this.currentUser=currentUser; this.audit=audit; this.invitation=invitation; this.policy=policy; this.mapper=mapper; this.clock=clock; }
    public UserDetailView execute(CreateUserCommand command) {
        Set<String> requestedRoles = command.roles()==null?Set.of():Set.copyOf(command.roles());
        Set<RoleName> roleNames = requestedRoles.stream().map(RoleName::of).collect(Collectors.toUnmodifiableSet());
        policy.validate(accounts.existsByEmail(command.email()), roleNames);
        if (!roleCatalog.allRolesExist(requestedRoles)) throw new IllegalArgumentException("UNKNOWN_ROLE");
        Set<UUID> teamIds = command.teamScopeIds()==null?Set.of():Set.copyOf(command.teamScopeIds());
        if (!teamCatalog.allTeamsExist(teamIds)) throw new IllegalArgumentException("UNKNOWN_TEAM_SCOPE");
        String temporaryPassword = passwordHash.generateTemporaryPassword();
        UserAccount saved = accounts.save(UserAccount.createNew(command.email(), command.displayName(), passwordHash.hash(temporaryPassword), clock.instant()));
        roles.replaceRoles(saved.id().value(), requestedRoles);
        scopes.replaceTeamScopes(saved.id().value(), teamIds);
        audit.userCreated(currentUser.currentUserId(), saved.id().value(), saved.email().value());
        if (command.sendInvitation()) invitation.sendInvitation(saved.id().value(), saved.email().value());
        return mapper.toDetail(saved, requestedRoles, teamIds, Map.of());
    }
}
