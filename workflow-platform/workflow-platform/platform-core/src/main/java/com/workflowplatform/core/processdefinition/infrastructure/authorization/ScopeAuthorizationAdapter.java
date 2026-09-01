package com.workflowplatform.core.processdefinition.infrastructure.authorization;

import com.workflowplatform.core.processdefinition.application.port.out.ScopeAuthorizationPort;
import java.util.UUID;

public final class ScopeAuthorizationAdapter implements ScopeAuthorizationPort { public void checkCanRead(UUID processDefinitionId) { } public void checkCanWrite(UUID processDefinitionId) { } }
