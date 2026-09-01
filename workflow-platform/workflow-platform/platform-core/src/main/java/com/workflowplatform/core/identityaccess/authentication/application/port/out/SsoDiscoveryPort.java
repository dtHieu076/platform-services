package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConnectionTestView;

public interface SsoDiscoveryPort {
    SsoConnectionTestView testDiscovery(String issuerUrl);
}
