package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.ReplaceUserRolesCommand;
import com.workflowplatform.core.identityaccess.user.application.mapper.UserViewMapper;
import com.workflowplatform.core.identityaccess.user.application.port.in.ReplaceUserRolesUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.*;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserRolePolicy;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.*;
import java.util.*;
import java.util.stream.Collectors;

public final class ReplaceUserRolesHandler implements ReplaceUserRolesUseCase {
    private final UserAccountRepositoryPort accounts; private final UserRoleRepositoryPort roles; private final UserTeamScopeRepositoryPort scopes; private final RoleCatalogPort roleCatalog; private final CurrentUserPort currentUser; private final UserAuditPort audit; private final UserRolePolicy policy; private final UserViewMapper mapper;
    public ReplaceUserRolesHandler(UserAccountRepositoryPort accounts, UserRoleRepositoryPort roles, UserTeamScopeRepositoryPort scopes, RoleCatalogPort roleCatalog, CurrentUserPort currentUser, UserAuditPort audit, UserRolePolicy policy, UserViewMapper mapper) { this.accounts=accounts; this.roles=roles; this.scopes=scopes; this.roleCatalog=roleCatalog; this.currentUser=currentUser; this.audit=audit; this.policy=policy; this.mapper=mapper; }
    public UserDetailView execute(ReplaceUserRolesCommand command) { var user = accounts.findById(command.userId()).orElseThrow(); Set<String> after = command.roles()==null?Set.of():Set.copyOf(command.roles()); if (!roleCatalog.allRolesExist(after)) throw new IllegalArgumentException("UNKNOWN_ROLE"); Set<String> before = roles.findRoleNamesByUserId(command.userId()); boolean lastAdmin = before.contains("platform_admin") && roles.countActiveUsersWithRole("platform_admin") <= 1; policy.validateReplaceRoles(UserId.of(currentUser.currentUserId()), UserId.of(command.userId()), before.stream().map(RoleName::of).collect(Collectors.toSet()), after.stream().map(RoleName::of).collect(Collectors.toSet()), lastAdmin); roles.replaceRoles(command.userId(), after); audit.userRolesReplaced(currentUser.currentUserId(), command.userId(), before, after); return mapper.toDetail(user, after, scopes.findTeamIdsByUserId(command.userId()), Map.of()); }
}
