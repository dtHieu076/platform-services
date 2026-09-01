package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.query.TestSsoConnectionQuery;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConnectionTestView;

public interface TestSsoConnectionUseCase {
    SsoConnectionTestView execute(TestSsoConnectionQuery command);
}
