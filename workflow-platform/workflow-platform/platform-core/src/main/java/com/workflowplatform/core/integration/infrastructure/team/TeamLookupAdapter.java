package com.workflowplatform.core.integration.infrastructure.team;

import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import java.util.UUID;

public final class TeamLookupAdapter implements TeamLookupPort {
    public boolean exists(UUID teamId) { return true; }
}
