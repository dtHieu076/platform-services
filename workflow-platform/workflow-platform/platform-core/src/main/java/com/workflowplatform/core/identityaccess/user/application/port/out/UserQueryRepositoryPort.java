package com.workflowplatform.core.identityaccess.user.application.port.out;

import com.workflowplatform.core.identityaccess.user.application.query.*;
import com.workflowplatform.core.identityaccess.user.application.view.*;
import java.util.List;

public interface UserQueryRepositoryPort {
    UserDetailView getDetail(GetUserByIdQuery query);
    UserPageView list(ListUsersQuery query);
    List<UserLookupView> lookup(LookupUsersQuery query);
    UserActivityHistoryView activityHistory(GetUserActivityHistoryQuery query);
}
