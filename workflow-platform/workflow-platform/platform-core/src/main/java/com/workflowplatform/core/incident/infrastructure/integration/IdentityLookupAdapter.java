package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.IdentityLookupPort;

public final class IdentityLookupAdapter implements IdentityLookupPort { public String displayName(java.util.UUID actorId){return actorId == null ? null : actorId.toString();} }
