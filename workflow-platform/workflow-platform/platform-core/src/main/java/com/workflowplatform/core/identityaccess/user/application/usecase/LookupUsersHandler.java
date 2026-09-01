package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.port.in.LookupUsersUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.query.LookupUsersQuery;
import com.workflowplatform.core.identityaccess.user.application.view.UserLookupView;
import java.util.List;

public final class LookupUsersHandler implements LookupUsersUseCase { private final UserQueryRepositoryPort queries; public LookupUsersHandler(UserQueryRepositoryPort queries) { this.queries=queries; } public List<UserLookupView> execute(LookupUsersQuery query) { return queries.lookup(query); } }
