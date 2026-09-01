package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.UserPageView;
import com.workflowplatform.core.identityaccess.user.application.query.ListUsersQuery;

public interface ListUsersUseCase {
    UserPageView execute(ListUsersQuery command);
}
