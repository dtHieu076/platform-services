package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.TestSsoConnectionUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.*;
import com.workflowplatform.core.identityaccess.authentication.application.query.TestSsoConnectionQuery;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConnectionTestView;

public final class TestSsoConnectionHandler implements TestSsoConnectionUseCase { private final SsoDiscoveryPort discovery; private final AuthenticationAuditPort audit; public TestSsoConnectionHandler(SsoDiscoveryPort discovery, AuthenticationAuditPort audit) { this.discovery=discovery; this.audit=audit; } public SsoConnectionTestView execute(TestSsoConnectionQuery query) { var view=discovery.testDiscovery(query.issuerUrl()); audit.ssoConnectionTested(query.issuerUrl(), view.success()); return view; } }
