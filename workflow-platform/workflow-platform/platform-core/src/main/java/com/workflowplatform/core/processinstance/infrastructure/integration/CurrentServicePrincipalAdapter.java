package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.CurrentServicePrincipalPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentServicePrincipalAdapter implements CurrentServicePrincipalPort {
  public UUID currentServiceId() {
    return null;
  }
}
