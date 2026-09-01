package com.workflowplatform.core.processdefinition.application.port.out;

public interface ProcessDefinitionCachePort {
    void evictDefinition(java.util.UUID processDefinitionId); void evictList(java.util.UUID environmentId);
}
