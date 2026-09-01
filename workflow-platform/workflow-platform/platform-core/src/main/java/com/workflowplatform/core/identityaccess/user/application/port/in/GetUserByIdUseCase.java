package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import com.workflowplatform.core.identityaccess.user.application.query.GetUserByIdQuery;

public interface GetUserByIdUseCase {
    UserDetailView execute(GetUserByIdQuery command);
}
