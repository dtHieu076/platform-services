package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.port.in.ListUsersUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.query.ListUsersQuery;
import com.workflowplatform.core.identityaccess.user.application.view.UserPageView;

public final class ListUsersHandler implements ListUsersUseCase { private final UserQueryRepositoryPort queries; public ListUsersHandler(UserQueryRepositoryPort queries) { this.queries=queries; } public UserPageView execute(ListUsersQuery query) { return queries.list(query); } }
