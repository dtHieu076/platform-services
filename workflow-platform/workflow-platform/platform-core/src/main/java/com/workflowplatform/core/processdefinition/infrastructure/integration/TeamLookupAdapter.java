package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.identityaccess.lookup.application.port.in.TeamLookupUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.TeamLookupPort;

import java.util.Objects;
import java.util.UUID;

public final class TeamLookupAdapter implements TeamLookupPort {

    private final TeamLookupUseCase teamLookup;

    public TeamLookupAdapter(TeamLookupUseCase teamLookup) {
        this.teamLookup = Objects.requireNonNull(
                teamLookup,
                "teamLookup"
        );
    }

    @Override
    public boolean exists(UUID teamId) {
        return teamId != null
                && teamLookup.findById(teamId).isPresent();
    }

    @Override
    public String displayName(UUID teamId) {
        if (teamId == null) {
            return null;
        }

        return teamLookup.findById(teamId)
                .map(view -> view.displayName())
                .orElse(null);
    }
}
