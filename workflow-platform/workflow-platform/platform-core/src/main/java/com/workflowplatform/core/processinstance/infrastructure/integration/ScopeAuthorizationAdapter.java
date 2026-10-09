package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.ScopeAuthorizationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ScopeAuthorizationAdapter implements ScopeAuthorizationPort {
  public boolean canRead(java.util.UUID processInstanceId) {
    return true;
  }

  public boolean canWrite(java.util.UUID processInstanceId) {
    return true;
  }
}
