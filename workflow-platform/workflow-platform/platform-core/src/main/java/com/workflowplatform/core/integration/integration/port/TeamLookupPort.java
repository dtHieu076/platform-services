package com.workflowplatform.core.integration.integration.port;

import java.util.Optional;
import java.util.UUID;

public interface TeamLookupPort {

  boolean exists(UUID teamId);

  Optional<TeamSummary> findSummary(UUID teamId);

  record TeamSummary(UUID id, String displayName) {}
}
