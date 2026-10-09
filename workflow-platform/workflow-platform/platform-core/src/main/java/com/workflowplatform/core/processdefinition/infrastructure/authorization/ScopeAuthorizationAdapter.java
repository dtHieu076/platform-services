package com.workflowplatform.core.processdefinition.infrastructure.authorization;

import com.workflowplatform.core.processdefinition.application.port.out.ScopeAuthorizationPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ScopeAuthorizationAdapter implements ScopeAuthorizationPort {
  public void checkCanRead(UUID processDefinitionId) {}

  public void checkCanWrite(UUID processDefinitionId) {}
}
