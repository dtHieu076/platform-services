package com.workflowplatform.core.processinstance.infrastructure.zeebe;

import com.workflowplatform.core.processinstance.application.port.out.ZeebeProcessInstanceModificationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ZeebeProcessInstanceModificationAdapter
    implements ZeebeProcessInstanceModificationPort {
  public void moveToken(
      Long zeebeProcessInstanceKey,
      Long fromElementInstanceKey,
      String toElementId,
      boolean cancelCurrentToken) {}
}
