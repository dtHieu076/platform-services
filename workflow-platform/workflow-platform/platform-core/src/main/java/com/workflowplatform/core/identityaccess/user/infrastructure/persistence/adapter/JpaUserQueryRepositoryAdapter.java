package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.user.application.port.out.UserQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.query.*;
import com.workflowplatform.core.identityaccess.user.application.view.*;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.*;
import org.springframework.data.domain.PageRequest;
import java.util.*;
import java.util.stream.Collectors;

public final class JpaUserQueryRepositoryAdapter implements UserQueryRepositoryPort {
 private final UserSpringDataRepository users; private final UserRoleSpringDataRepository roles; private final UserTeamScopeSpringDataRepository scopes;
 public JpaUserQueryRepositoryAdapter(UserSpringDataRepository users, UserRoleSpringDataRepository roles, UserTeamScopeSpringDataRepository scopes) { this.users=users; this.roles=roles; this.scopes=scopes; }
 public UserDetailView getDetail(GetUserByIdQuery q) { var u=users.findById(q.userId()).orElseThrow(); var rs=roles.findRoleNamesByUserId(q.userId()); var ts=scopes.findTeamIdsByUserId(q.userId()); return new UserDetailView(u.getId(),u.getEmail(),u.getDisplayName(),rs,ts,Map.of(),u.getDeletedAt()!=null||"disabled".equals(u.getStatus()),u.getCreatedAt(),u.getUpdatedAt(),u.getLastLoginAt()); }
 public UserPageView list(ListUsersQuery q) { int page=Math.max(q.page(),1)-1; int size=q.pageSize()<=0?20:Math.min(q.pageSize(),100); var p=users.findAll(PageRequest.of(page,size)); var items=p.stream().map(u -> new UserView(u.getId(),u.getEmail(),u.getDisplayName(),roles.findRoleNamesByUserId(u.getId()),scopes.findTeamIdsByUserId(u.getId()),u.getDeletedAt()!=null||"disabled".equals(u.getStatus()),u.getCreatedAt(),u.getUpdatedAt(),u.getLastLoginAt())).collect(Collectors.toList()); return new UserPageView(items,p.getTotalElements(),q.page(),size); }
 public List<UserLookupView> lookup(LookupUsersQuery q) { return users.findAll(PageRequest.of(0, Math.max(1, Math.min(q.limit(),50)))).stream().map(u -> new UserLookupView(u.getId(),u.getEmail(),u.getDisplayName())).toList(); }
 public UserActivityHistoryView activityHistory(GetUserActivityHistoryQuery q) { return new UserActivityHistoryView(List.of(),0,q.page(),q.pageSize()); }
}
