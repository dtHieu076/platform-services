package com.workflowplatform.core.processdefinition.domain.policy;

public final class ProcessOwnerPolicy {
    public void validateOwner(java.util.UUID ownerTeamId, boolean teamExists) { if (ownerTeamId == null) throw new IllegalArgumentException("OWNER_TEAM_REQUIRED"); if (!teamExists) throw new IllegalStateException("OWNER_TEAM_NOT_FOUND"); }
}
