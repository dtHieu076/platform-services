package com.workflowplatform.core.incident.integration;

import java.util.UUID;

public interface IdentityLookupPort {
  String displayName(UUID actorId);
}
