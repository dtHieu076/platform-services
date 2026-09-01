package com.workflowplatform.core.identityaccess.authentication.infrastructure.sso;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoDiscoveryPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConnectionTestView;

public final class OidcDiscoveryAdapter implements SsoDiscoveryPort { public SsoConnectionTestView testDiscovery(String issuerUrl) { return new SsoConnectionTestView(true,"OK",0L); } }
