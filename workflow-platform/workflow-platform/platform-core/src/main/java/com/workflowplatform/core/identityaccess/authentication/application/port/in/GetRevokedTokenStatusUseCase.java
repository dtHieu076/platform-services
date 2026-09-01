package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.query.GetRevokedTokenStatusQuery;
import com.workflowplatform.core.identityaccess.authentication.application.view.RevokedTokenStatusView;

public interface GetRevokedTokenStatusUseCase {
    RevokedTokenStatusView execute(GetRevokedTokenStatusQuery command);
}
