package com.workflowplatform.core.processdefinition.application.port.out;

public interface ScopeAuthorizationPort {
    void checkCanRead(java.util.UUID processDefinitionId); void checkCanWrite(java.util.UUID processDefinitionId);
}
