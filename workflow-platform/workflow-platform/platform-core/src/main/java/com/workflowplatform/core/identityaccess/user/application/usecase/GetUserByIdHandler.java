package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.port.in.GetUserByIdUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.query.GetUserByIdQuery;
import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;

public final class GetUserByIdHandler implements GetUserByIdUseCase { private final UserQueryRepositoryPort queries; public GetUserByIdHandler(UserQueryRepositoryPort queries) { this.queries=queries; } public UserDetailView execute(GetUserByIdQuery query) { return queries.getDetail(query); } }
