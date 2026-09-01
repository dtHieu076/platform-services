package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.ProcessDefinitionLookupPort;

public final class ProcessDefinitionLookupAdapter implements ProcessDefinitionLookupPort { public String processName(java.util.UUID processDefinitionId){return processDefinitionId == null ? null : processDefinitionId.toString();} }
