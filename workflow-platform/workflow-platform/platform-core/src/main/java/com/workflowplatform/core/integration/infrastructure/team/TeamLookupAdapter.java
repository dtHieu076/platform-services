package com.workflowplatform.core.integration.infrastructure.team;

import com.workflowplatform.core.identityaccess.lookup.application.port.in.TeamLookupUseCase;
import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import com.workflowplatform.core.integration.application.port.out.TeamSummary;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class TeamLookupAdapter implements TeamLookupPort {

    private final TeamLookupUseCase lookup;

    public TeamLookupAdapter(TeamLookupUseCase lookup) {
        this.lookup = Objects.requireNonNull(lookup, "lookup");
    }

    @Override
    public boolean exists(UUID teamId) {
        return findSummary(teamId).isPresent();
    }

    @Override
    public Optional<TeamSummary> findSummary(UUID teamId) {
        if (teamId == null) {
            return Optional.empty();
        }

        return lookup.findById(teamId).map(team -> new TeamSummary(team.id(), team.displayName()));
    }
}