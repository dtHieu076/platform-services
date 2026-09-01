package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.processdefinition.application.port.out.TeamLookupPort;

public final class TeamLookupAdapter implements TeamLookupPort { public boolean exists(java.util.UUID teamId) { return teamId != null; } public String displayName(java.util.UUID teamId) { return teamId == null ? null : teamId.toString(); } }
