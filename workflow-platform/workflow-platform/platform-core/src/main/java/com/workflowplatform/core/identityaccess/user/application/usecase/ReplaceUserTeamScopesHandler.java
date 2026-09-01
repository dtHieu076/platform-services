package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.command.ReplaceUserTeamScopesCommand;
import com.workflowplatform.core.identityaccess.user.application.mapper.UserViewMapper;
import com.workflowplatform.core.identityaccess.user.application.port.in.ReplaceUserTeamScopesUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.*;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserTeamScopePolicy;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.TeamId;
import java.util.*;
import java.util.stream.Collectors;

public final class ReplaceUserTeamScopesHandler implements ReplaceUserTeamScopesUseCase {
    private final UserAccountRepositoryPort accounts; private final UserRoleRepositoryPort roles; private final UserTeamScopeRepositoryPort scopes; private final TeamCatalogPort teamCatalog; private final UserSessionPort sessions; private final CurrentUserPort currentUser; private final UserAuditPort audit; private final UserTeamScopePolicy policy; private final UserViewMapper mapper;
    public ReplaceUserTeamScopesHandler(UserAccountRepositoryPort accounts, UserRoleRepositoryPort roles, UserTeamScopeRepositoryPort scopes, TeamCatalogPort teamCatalog, UserSessionPort sessions, CurrentUserPort currentUser, UserAuditPort audit, UserTeamScopePolicy policy, UserViewMapper mapper) { this.accounts=accounts; this.roles=roles; this.scopes=scopes; this.teamCatalog=teamCatalog; this.sessions=sessions; this.currentUser=currentUser; this.audit=audit; this.policy=policy; this.mapper=mapper; }
    public UserDetailView execute(ReplaceUserTeamScopesCommand command) { var user = accounts.findById(command.userId()).orElseThrow(); Set<UUID> after = command.teamIds()==null?Set.of():Set.copyOf(command.teamIds()); policy.validateReplaceScopes(after.stream().map(TeamId::of).collect(Collectors.toSet()), teamCatalog.allTeamsExist(after)); Set<UUID> before = scopes.findTeamIdsByUserId(command.userId()); scopes.replaceTeamScopes(command.userId(), after); sessions.invalidateAllSessions(command.userId()); audit.userTeamScopesReplaced(currentUser.currentUserId(), command.userId(), before, after); return mapper.toDetail(user, roles.findRoleNamesByUserId(command.userId()), after, Map.of()); }
}
