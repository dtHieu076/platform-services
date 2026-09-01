package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.ScopeAuthorizationPort;

public final class ScopeAuthorizationAdapter implements ScopeAuthorizationPort { public boolean canRead(java.util.UUID processInstanceId){return true;} public boolean canWrite(java.util.UUID processInstanceId){return true;} }
