package com.workflowplatform.core.processinstance.application.port.out;

public interface ZeebeProcessInstanceModificationPort {
  void moveToken(
      Long zeebeProcessInstanceKey,
      Long fromElementInstanceKey,
      String toElementId,
      boolean cancelCurrentToken);
}
