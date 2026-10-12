package com.workflowplatform.core.processinstance.integration.port;

/** Port wrap Zeebe SDK cho modify process instance (move token). */
public interface ZeebeProcessInstanceModificationPort {

  void moveToken(
      Long zeebeProcessInstanceKey,
      Long fromElementInstanceKey,
      String toElementId,
      boolean cancelCurrentToken);
}
