package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.ProcessDefinitionLookupPort;

public final class ProcessDefinitionLookupAdapter implements ProcessDefinitionLookupPort { public DefinitionInfo requireActiveByProcessKey(java.util.UUID environmentId, String processKey){return new DefinitionInfo(java.util.UUID.randomUUID(), processKey, processKey, 1, true);} }
