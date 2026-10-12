package com.workflowplatform.core.processdefinition.integration;

import java.util.UUID;

public interface TeamLookupPort {
  boolean exists(UUID teamId);

  String displayName(UUID teamId);
}
