package com.workflowplatform.core.integration.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface TeamLookupPort {

    boolean exists(UUID teamId);

    Optional<TeamSummary> findSummary(UUID teamId);
}