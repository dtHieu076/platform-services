package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.query.LookupUsersQuery;

public interface LookupUsersUseCase {
    java.util.List<com.workflowplatform.core.identityaccess.user.application.view.UserLookupView> execute(LookupUsersQuery command);
}
