package com.workflowplatform.core.processinstance.infrastructure.zeebe;

import com.workflowplatform.core.processinstance.application.port.out.ZeebeProcessInstanceModificationPort;

public final class ZeebeProcessInstanceModificationAdapter implements ZeebeProcessInstanceModificationPort { public void moveToken(Long zeebeProcessInstanceKey, Long fromElementInstanceKey, String toElementId, boolean cancelCurrentToken){} }
