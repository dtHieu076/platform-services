package com.workflowplatform.core.processinstance.application.port.out;

public interface ScopeAuthorizationPort {
    boolean canRead(java.util.UUID processInstanceId); boolean canWrite(java.util.UUID processInstanceId);
}
