package com.workflowplatform.core.identityaccess.user.application.usecase;

import com.workflowplatform.core.identityaccess.user.application.port.in.GetUserActivityHistoryUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.query.GetUserActivityHistoryQuery;
import com.workflowplatform.core.identityaccess.user.application.view.UserActivityHistoryView;

public final class GetUserActivityHistoryHandler implements GetUserActivityHistoryUseCase { private final UserQueryRepositoryPort queries; public GetUserActivityHistoryHandler(UserQueryRepositoryPort queries) { this.queries=queries; } public UserActivityHistoryView execute(GetUserActivityHistoryQuery query) { return queries.activityHistory(query); } }
